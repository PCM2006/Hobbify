package com.app.hobbify;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.servlet.Filter;

import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
class InscritosEmpresaTests {

    private static final String RUTA = "/api/v1/empresas/me/publicaciones/{id}/inscritos";
    private static final String EXCEL_PUBLICACION = RUTA + ".xlsx";
    private static final String EXCEL_EMPRESA = "/api/v1/empresas/me/publicaciones/inscritos.xlsx";
    private static final String XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    private static final String ORGANIZADORA = "organizadora-hu17@example.test";
    private static final String OTRA_EMPRESA = "otra-empresa-hu17@example.test";
    private static final String INSCRITA = "inscrita-hu17@example.test";
    private static final String CANCELADA = "cancelada-hu17@example.test";

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private WebApplicationContext contextoWeb;

    private MockMvc mvc;
    private long idEmpresa;
    private long idPublicacion;

    @BeforeEach
    void prepararPublicacion() {
        mvc = MockMvcBuilders.webAppContextSetup(contextoWeb)
                .addFilters(contextoWeb.getBean("springSecurityFilterChain", Filter.class))
                .build();
        idEmpresa = crearEmpresa(ORGANIZADORA);
        idPublicacion = crearPublicacion(idEmpresa, "Taller de integración");
    }

    private long crearPublicacion(long empresa, String titulo) {
        long publicacion = jdbc.queryForObject("""
                INSERT INTO public.publicaciones (id_empresa, tipo, titulo, descripcion, estado, inscripcion, publicada_en)
                VALUES (?, 'taller', ?, 'Descripción', 'publicada', 'abierta', now())
                RETURNING id_publicacion
                """, Long.class, empresa, titulo);
        jdbc.update("""
                INSERT INTO public.talleres (id_publicacion, inicio_en, modalidad, ubicacion)
                VALUES (?, now() + interval '1 day', 'presencial', 'Santa Cruz')
                """, publicacion);
        return publicacion;
    }

    @Test
    void organizadoraVeListaVaciaYDespuesLosDatosYEstadosDeLasInscripciones() throws Exception {
        MockHttpSession organizadora = sesion(ORGANIZADORA);
        mvc.perform(get(RUTA, idPublicacion).session(organizadora))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        long idConfirmada = inscribir(idPublicacion, crearUsuario("Ana", "Pérez", INSCRITA), "2026-11-27T14:00:00Z");
        long idCancelada = inscribir(idPublicacion, crearUsuario("Sol", null, CANCELADA), "2026-11-28T14:00:00Z");
        jdbc.update("UPDATE public.inscripciones SET estado = 'cancelada' WHERE id_inscripcion = ?", idCancelada);

        mvc.perform(get(RUTA, idPublicacion).session(organizadora))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        [
                          {"idInscripcion": %d, "nombre": "Sol", "correo": "%s",
                           "creadaEn": "2026-11-28T14:00:00Z", "estado": "cancelada"},
                          {"idInscripcion": %d, "nombre": "Ana Pérez", "correo": "%s",
                           "creadaEn": "2026-11-27T14:00:00Z", "estado": "confirmada"}
                        ]
                        """.formatted(idCancelada, CANCELADA, idConfirmada, INSCRITA),
                        JsonCompareMode.STRICT));
    }

    @Test
    void soloLaEmpresaDueñaPuedeVerLosDatosDeUnaPublicacion() throws Exception {
        crearEmpresa(OTRA_EMPRESA);
        inscribir(idPublicacion, crearUsuario("Ana", "Pérez", INSCRITA), "2026-11-27T14:00:00Z");

        mvc.perform(get(RUTA, idPublicacion)).andExpect(status().isUnauthorized());
        mvc.perform(get(RUTA, idPublicacion).session(sesion(INSCRITA))).andExpect(status().isForbidden());
        mvc.perform(get(RUTA, idPublicacion).session(sesion(OTRA_EMPRESA))).andExpect(status().isNotFound());
        mvc.perform(get(RUTA, 0).session(sesion(ORGANIZADORA))).andExpect(status().isNotFound());

        jdbc.update("UPDATE public.usuarios SET estado = 'inactivo' WHERE correo = ?", ORGANIZADORA);
        mvc.perform(get(RUTA, idPublicacion).session(sesion(ORGANIZADORA))).andExpect(status().isUnauthorized());
    }

    @Test
    void descargaInscripcionesDeUnaPublicacionYElConsolidadoSinIncluirOtrasEmpresas() throws Exception {
        long segunda = crearPublicacion(idEmpresa, "=1+1");
        long ajena = crearPublicacion(crearEmpresa(OTRA_EMPRESA), "Taller ajeno");
        long usuaria = crearUsuario("Ana", "Pérez", INSCRITA);
        inscribir(idPublicacion, usuaria, "2026-11-27T14:00:00Z");
        long cancelada = inscribir(segunda, usuaria, "2026-11-28T14:00:00Z");
        inscribir(ajena, usuaria, "2026-11-29T14:00:00Z");
        jdbc.update("UPDATE public.inscripciones SET estado = 'cancelada' WHERE id_inscripcion = ?", cancelada);

        byte[] individual = mvc.perform(get(EXCEL_PUBLICACION, idPublicacion).session(sesion(ORGANIZADORA)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(XLSX))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"inscritos-publicacion-" + idPublicacion + ".xlsx\""))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andReturn().getResponse().getContentAsByteArray();
        try (var libro = new XSSFWorkbook(new ByteArrayInputStream(individual))) {
            var hoja = libro.getSheet("Inscripciones");
            assertThat(hoja.getPhysicalNumberOfRows()).isEqualTo(2);
            var fila = hoja.getRow(1);
            assertThat(fila.getCell(0).getStringCellValue()).isEqualTo("Taller de integración");
            assertThat(fila.getCell(1).getStringCellValue()).isEqualTo("Ana Pérez");
            assertThat(fila.getCell(2).getStringCellValue()).isEqualTo(INSCRITA);
            assertThat(DateUtil.isCellDateFormatted(fila.getCell(3))).isTrue();
            assertThat(fila.getCell(3).getLocalDateTimeCellValue()).isEqualTo(LocalDateTime.of(2026, 11, 27, 10, 0));
            assertThat(fila.getCell(4).getStringCellValue()).isEqualTo("confirmada");
        }

        byte[] consolidado = mvc.perform(get(EXCEL_EMPRESA).session(sesion(ORGANIZADORA)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"inscritos-empresa.xlsx\""))
                .andReturn().getResponse().getContentAsByteArray();
        try (var libro = new XSSFWorkbook(new ByteArrayInputStream(consolidado))) {
            var hoja = libro.getSheet("Inscripciones");
            assertThat(hoja.getPhysicalNumberOfRows()).isEqualTo(3);
            var canceladaExportada = List.of(hoja.getRow(1), hoja.getRow(2)).stream()
                    .filter(fila -> fila.getCell(4).getStringCellValue().equals("cancelada"))
                    .findFirst().orElseThrow();
            assertThat(canceladaExportada.getCell(0).getCellType()).isEqualTo(CellType.STRING);
            assertThat(canceladaExportada.getCell(0).getStringCellValue()).isEqualTo("=1+1");
        }
    }

    @Test
    void exportaTodasLasInscripcionesAunqueSuperenUnaPagina() throws Exception {
        long segunda = crearPublicacion(idEmpresa, "Segundo taller de exportación");
        for (int i = 0; i < 33; i++) {
            long usuario = crearUsuario("Persona " + i, null, "excel-volumen-" + i + "@example.test");
            inscribir(idPublicacion, usuario, "2026-11-27T14:00:00Z");
            inscribir(segunda, usuario, "2026-11-27T14:00:00Z");
        }
        byte[] individual = mvc.perform(get(EXCEL_PUBLICACION, idPublicacion).session(sesion(ORGANIZADORA)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        byte[] consolidado = mvc.perform(get(EXCEL_EMPRESA).session(sesion(ORGANIZADORA)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try (var libro = new XSSFWorkbook(new ByteArrayInputStream(individual))) {
            assertThat(libro.getSheet("Inscripciones").getPhysicalNumberOfRows()).isEqualTo(34);
        }
        try (var libro = new XSSFWorkbook(new ByteArrayInputStream(consolidado))) {
            assertThat(libro.getSheet("Inscripciones").getPhysicalNumberOfRows()).isEqualTo(67);
        }
    }

    @Test
    void elExcelVacioConservaEncabezadosYLosArchivosSonPrivados() throws Exception {
        crearEmpresa(OTRA_EMPRESA);
        crearUsuario("Ana", null, INSCRITA);
        mvc.perform(get(EXCEL_PUBLICACION, idPublicacion)).andExpect(status().isUnauthorized());
        mvc.perform(get(EXCEL_PUBLICACION, idPublicacion).session(sesion(OTRA_EMPRESA))).andExpect(status().isNotFound());
        mvc.perform(get(EXCEL_EMPRESA).session(sesion(INSCRITA))).andExpect(status().isForbidden());

        byte[] archivo = mvc.perform(get(EXCEL_PUBLICACION, idPublicacion).session(sesion(ORGANIZADORA)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        try (var libro = new XSSFWorkbook(new ByteArrayInputStream(archivo))) {
            var hoja = libro.getSheet("Inscripciones");
            assertThat(hoja.getPhysicalNumberOfRows()).isEqualTo(1);
            List<String> columnas = new ArrayList<>();
            hoja.getRow(0).forEach(celda -> columnas.add(celda.getStringCellValue()));
            assertThat(columnas)
                    .containsExactly("Publicación", "Nombre", "Correo", "Fecha de inscripción", "Estado");
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 100})
    void empresaNoPuedeInscribirseEnSuPropioTallerAunqueLlameDirectamenteALaApi(int precio) throws Exception {
        jdbc.update("UPDATE public.publicaciones SET precio = ?, moneda = 'BOB' WHERE id_publicacion = ?",
                precio, idPublicacion);

        solicitarInscripcion(ORGANIZADORA)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("No puedes inscribirte en tu propia publicación"));

        assertThat(jdbc.queryForObject("SELECT count(*) FROM public.inscripciones WHERE id_publicacion = ?",
                Long.class, idPublicacion)).isZero();
    }

    @Test
    void empresaPuedeInscribirseEnElTallerDeOtraEmpresa() throws Exception {
        crearEmpresa(OTRA_EMPRESA);

        solicitarInscripcion(OTRA_EMPRESA)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("confirmada"))
                .andExpect(jsonPath("$.idPublicacion").value(idPublicacion));
    }

    @Test
    void usuarioPersonalPuedeSeguirInscribiendoseEnUnTaller() throws Exception {
        crearUsuario("Ana", "Pérez", INSCRITA);

        solicitarInscripcion(INSCRITA)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("confirmada"));
    }

    private ResultActions solicitarInscripcion(String correo) throws Exception {
        MockHttpSession sesion = sesion(correo);
        var respuesta = mvc.perform(get("/api/v1/auth/csrf").session(sesion))
                .andExpect(status().isOk()).andReturn();
        var token = (CsrfToken) respuesta.getRequest().getAttribute(CsrfToken.class.getName());
        return mvc.perform(post("/api/v1/inscripciones").session(sesion)
                .header(token.getHeaderName(), token.getToken())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idPublicacion\":" + idPublicacion + "}"));
    }

    private long crearEmpresa(String correo) {
        long id = crearUsuario("Organizadora", null, correo);
        jdbc.update("INSERT INTO public.empresas (id_usuario, nombre_comercial) VALUES (?, 'Empresa de prueba')", id);
        return id;
    }

    private long crearUsuario(String nombre, String apellido, String correo) {
        return jdbc.queryForObject("""
                INSERT INTO public.usuarios (nombre, apellido, correo, contrasena_hash)
                VALUES (?, ?, ?, 'hash-de-prueba') RETURNING id_usuario
                """, Long.class, nombre, apellido, correo);
    }

    private long inscribir(long idPublicacion, long idUsuario, String creadaEn) {
        return jdbc.queryForObject("""
                INSERT INTO public.inscripciones (id_usuario, id_publicacion, importe_acordado, creada_en)
                VALUES (?, ?, 0, CAST(? AS timestamptz)) RETURNING id_inscripcion
                """, Long.class, idUsuario, idPublicacion, creadaEn);
    }

    private MockHttpSession sesion(String correo) {
        var sesion = new MockHttpSession();
        var autenticacion = UsernamePasswordAuthenticationToken.authenticated(correo, null, List.of());
        sesion.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                new SecurityContextImpl(autenticacion));
        return sesion;
    }
}
