package com.app.hobbify;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;
import com.app.hobbify.model.TipoCuenta;
import com.app.hobbify.service.CuentaService;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
class Sprint12AcceptanceTests {
    @Autowired WebApplicationContext context;
    @Autowired JdbcTemplate jdbc;
    @Autowired CuentaService cuentas;
    @Autowired ObjectMapper json;
    MockMvc mvc;
    MockHttpSession empresa, otraEmpresa, usuario;
    long empresaId, otraEmpresaId, usuarioId, etiqueta1, etiqueta2;

    @BeforeEach
    void datos() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
        empresaId = cuenta("empresa@sprint.test", TipoCuenta.EMPRESA);
        otraEmpresaId = cuenta("otra@sprint.test", TipoCuenta.EMPRESA);
        usuarioId = cuenta("usuario@sprint.test", TipoCuenta.USUARIO);
        empresa = sesion("empresa@sprint.test");
        otraEmpresa = sesion("otra@sprint.test");
        usuario = sesion("usuario@sprint.test");
        etiqueta1 = jdbc.queryForObject("INSERT INTO public.categorias(nombre) VALUES ('Pintura sprint') RETURNING id_categoria", Long.class);
        etiqueta2 = jdbc.queryForObject("INSERT INTO public.categorias(nombre) VALUES ('Creatividad sprint') RETURNING id_categoria", Long.class);
    }

    @ParameterizedTest @ValueSource(strings = {"USUARIO", "EMPRESA"})
    void registroLoginRecuperacionDeSesionYCierrePorRol(String tipo) throws Exception {
        var payload = Map.of("nombre", "Nueva", "correo", "nueva@sprint.test", "contrasena", "Segura123!",
                "tipo", tipo, "nombreComercial", "Empresa nueva");
        var anonima = new MockHttpSession();
        escribir(post("/api/v1/auth/registro"), anonima, payload).andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value(tipo)).andExpect(jsonPath("$.hash").doesNotExist());
        escribir(post("/api/v1/auth/login"), anonima, Map.of("correo", " NUEVA@sprint.test ", "contrasena", "Segura123!"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tipo").value(tipo));
        mvc.perform(get("/api/v1/auth/me").session(anonima)).andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("nueva@sprint.test"));
        escribir(post("/api/v1/auth/logout"), anonima, null).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test void registroYLoginValidanDatosYDuplicados() throws Exception {
        var s = new MockHttpSession();
        escribir(post("/api/v1/auth/registro"), s, Map.of("nombre", "X", "correo", "usuario@sprint.test", "contrasena", "Segura123!", "tipo", "USUARIO"))
                .andExpect(status().isConflict());
        escribir(post("/api/v1/auth/registro"), s, Map.of("nombre", "X", "correo", "invalido", "contrasena", "corta", "tipo", "USUARIO"))
                .andExpect(status().isBadRequest());
        escribir(post("/api/v1/auth/registro"), s, Map.of("nombre", "X", "correo", "sinempresa@sprint.test", "contrasena", "Segura123!", "tipo", "EMPRESA"))
                .andExpect(status().isBadRequest());
        escribir(post("/api/v1/auth/login"), s, Map.of("correo", "usuario@sprint.test", "contrasena", "incorrecta"))
                .andExpect(status().isUnauthorized());
    }

    @Test void rolesYCsrfProtegenLaGestion() throws Exception {
        mvc.perform(get("/api/v1/publicaciones/mias")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/publicaciones/mias").session(usuario)).andExpect(status().isForbidden());
        escribir(post("/api/v1/publicaciones"), usuario, publicacion("lugar")).andExpect(status().isForbidden());
        escribir(put("/api/v1/empresas/me"), usuario, Map.of("nombreComercial", "Ajena")).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/publicaciones").session(empresa).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(publicacion("lugar")))).andExpect(status().isForbidden());
    }

    @ParameterizedTest @ValueSource(strings = {"lugar", "taller", "charla"})
    void creaPublicacionPorTipoConTodasLasEtiquetasYLaExponePublicamente(String tipo) throws Exception {
        long id = crear(empresa, publicacion(tipo));
        mvc.perform(get("/api/v1/publicaciones/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value(tipo)).andExpect(jsonPath("$.idEmpresa").value(empresaId))
                .andExpect(jsonPath("$.categorias.length()").value(2)).andExpect(jsonPath("$.publicadaEn").isNotEmpty())
                .andExpect(jsonPath("$.inscripcion").value("abierta"));
        mvc.perform(get("/api/v1/busquedas").param("tipo", tipo).param("q", "Sprint"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(id));
        mvc.perform(get("/api/v1/empresas/{id}", empresaId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.publicaciones[0].id").value(id))
                .andExpect(jsonPath("$.publicaciones[0].categorias.length()").value(2));
    }

    @ParameterizedTest @ValueSource(strings = {"borrador", "archivada"})
    void detallePrivadoSoloVisibleParaPropietaria(String estado) throws Exception {
        var data = publicacion("lugar"); data.put("estado", estado);
        long id = crear(empresa, data);
        mvc.perform(get("/api/v1/publicaciones/{id}", id)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/publicaciones/{id}", id).session(empresa)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/publicaciones/mias/{id}", id).session(empresa)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/publicaciones/mias/{id}", id).session(otraEmpresa)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/publicaciones/mias/{id}", id).session(usuario)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/publicaciones/mias/{id}", id)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/empresas/{id}", empresaId)).andExpect(jsonPath("$.publicaciones").isEmpty());
        mvc.perform(get("/api/v1/busquedas").param("q", "Sprint")).andExpect(jsonPath("$.content").isEmpty());
    }

    @Test void lasResenasNoExponenUnaPublicacionArchivada() throws Exception {
        long id = crear(empresa, publicacion("taller"));
        String body = inscribir(usuario, id).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long inscripcion = ((Number) JsonPath.read(body, "$.idInscripcion")).longValue();
        escribir(post("/api/v1/resenas"), usuario, Map.of("idInscripcion", inscripcion, "puntuacion", 5, "comentario", "Comentario privado al archivar"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/resenas/publicacion/{id}", id)).andExpect(jsonPath("$.length()").value(1));
        jdbc.update("UPDATE public.publicaciones SET estado = 'archivada' WHERE id_publicacion = ?", id);
        mvc.perform(get("/api/v1/resenas/publicacion/{id}", id)).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
    }

    @Test void listadoPropioAislaEmpresasYEntregaFechaYEstadoDeInscripcion() throws Exception {
        long propia = crear(empresa, publicacion("taller"));
        crear(otraEmpresa, publicacion("charla"));
        mvc.perform(get("/api/v1/publicaciones/mias").session(empresa)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(propia))
                .andExpect(jsonPath("$[0].publicadaEn").isNotEmpty()).andExpect(jsonPath("$[0].inscripcion").value("abierta"));
    }

    @Test void perfilGuardaYPublicaTodosLosContactosSinCambiarOtraEmpresa() throws Exception {
        Map<String,Object> data = Map.of("nombreComercial", "Nombre actualizado", "descripcion", "Descripción nueva",
                "correoPublico", "contacto@sprint.test", "telefonoPublico", "12345", "whatsapp", "67890",
                "sitioWeb", "https://example.com", "instagramUrl", "https://instagram.com/prueba", "facebookUrl", "https://facebook.com/prueba");
        escribir(put("/api/v1/empresas/me"), empresa, data).andExpect(status().isOk());
        mvc.perform(get("/api/v1/empresas/{id}", empresaId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil.nombreComercial").value("Nombre actualizado"))
                .andExpect(jsonPath("$.perfil.instagramUrl").value(data.get("instagramUrl")))
                .andExpect(jsonPath("$.perfil.facebookUrl").value(data.get("facebookUrl")))
                .andExpect(jsonPath("$.perfil.correoPublico").value(data.get("correoPublico")));
        mvc.perform(get("/api/v1/empresas/me").session(otraEmpresa)).andExpect(jsonPath("$.nombreComercial").value("Empresa"));
    }

    @Test void busquedaCombinaTextoDeDescripcionTipoYEtiquetasYSinResultados() throws Exception {
        long id = crear(empresa, publicacion("taller"));
        mvc.perform(get("/api/v1/busquedas").param("q", "acuarelas").param("tipo", "taller")
                .param("etiquetas", "Pintura sprint", "Creatividad sprint"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(id));
        mvc.perform(get("/api/v1/busquedas").param("q", "zzzzsincoincidencias"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").isEmpty());
    }

    @ParameterizedTest @ValueSource(strings = {"lugar", "taller", "charla"})
    void inscripcionGratuitaPersisteUnaSolaVezYMuestraSuEstado(String tipo) throws Exception {
        long id = crear(empresa, publicacion(tipo));
        inscribir(usuario, id).andExpect(status().isCreated()).andExpect(jsonPath("$.estado").value("confirmada"));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM public.inscripciones WHERE id_publicacion = ?", Long.class, id)).isEqualTo(1);
        mvc.perform(get("/api/v1/inscripciones/mias").session(usuario)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idPublicacion").value(id)).andExpect(jsonPath("$[0].estado").value("confirmada"));
        mvc.perform(get("/api/v1/inscripciones/mias").session(otraEmpresa)).andExpect(jsonPath("$").isEmpty());
        // Keep the expected constraint violation last: MockMvc shares this test transaction.
        inscribir(usuario, id).andExpect(status().isConflict());
    }

    @ParameterizedTest @ValueSource(strings = {"cerrada", "no_aplica"})
    void noPermiteInscripcionCerradaONoAplicable(String estado) throws Exception {
        var data = publicacion("lugar"); data.put("inscripcion", estado);
        long id = crear(empresa, data);
        inscribir(usuario, id).andExpect(status().isBadRequest());
    }

    @Test void cupoYPropiedadProtegenInscripciones() throws Exception {
        var data = publicacion("lugar"); data.put("cupoMaximo", 1);
        long id = crear(empresa, data);
        inscribir(empresa, id).andExpect(status().isForbidden());
        inscribir(usuario, id).andExpect(status().isCreated());
        inscribir(otraEmpresa, id).andExpect(status().isBadRequest());
    }

    @Test void validaFechasYUbicacionesAntesDeCrear() throws Exception {
        var fechas = publicacion("taller"); fechas.put("finEn", "2026-01-01T10:00:00Z");
        escribir(post("/api/v1/publicaciones"), empresa, fechas).andExpect(status().isBadRequest());
        var ubicacion = publicacion("charla"); ubicacion.remove("ubicacion");
        escribir(post("/api/v1/publicaciones"), empresa, ubicacion).andExpect(status().isBadRequest());
        var lugar = publicacion("lugar"); lugar.put("ciudad", "   ");
        escribir(post("/api/v1/publicaciones"), empresa, lugar).andExpect(status().isBadRequest());
    }

    @Test void noUsaLugarDeOtraEmpresa() throws Exception {
        long ajeno = crear(otraEmpresa, publicacion("lugar"));
        var data = publicacion("taller"); data.remove("ubicacion"); data.put("idLugar", ajeno);
        escribir(post("/api/v1/publicaciones"), empresa, data).andExpect(status().isBadRequest());
    }

    @Test void actividadVinculadaMuestraDireccionRealDelLugar() throws Exception {
        long lugar = crear(empresa, publicacion("lugar"));
        var data = publicacion("taller"); data.remove("ubicacion"); data.put("idLugar", lugar);
        long id = crear(empresa, data);
        mvc.perform(get("/api/v1/publicaciones/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.ciudad").value("Santa Cruz")).andExpect(jsonPath("$.direccion").value("Calle de prueba 12"));
    }

    @Test void listaInscritosSoloPropietariaConDatosCompletosYEstadoVacio() throws Exception {
        long id = crear(empresa, publicacion("lugar"));
        mvc.perform(get("/api/v1/empresas/me/publicaciones/{id}/inscritos", id).session(empresa))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        inscribir(usuario, id).andExpect(status().isCreated());
        mvc.perform(get("/api/v1/empresas/me/publicaciones/{id}/inscritos", id).session(empresa))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].nombre").value("Persona"))
                .andExpect(jsonPath("$[0].correo").value("usuario@sprint.test"))
                .andExpect(jsonPath("$[0].creadaEn").isNotEmpty()).andExpect(jsonPath("$[0].estado").value("confirmada"));
        mvc.perform(get("/api/v1/empresas/me/publicaciones/{id}/inscritos", id).session(otraEmpresa)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/empresas/me/publicaciones/{id}/inscritos", id).session(usuario)).andExpect(status().isForbidden());
    }

    private Map<String,Object> publicacion(String tipo) {
        var data = new LinkedHashMap<String,Object>();
        data.put("tipo", tipo); data.put("titulo", "Sprint " + tipo); data.put("descripcion", "Aprender acuarelas en comunidad");
        data.put("estado", "publicada"); data.put("inscripcion", "abierta"); data.put("precio", 0); data.put("moneda", "BOB");
        data.put("categoriaIds", List.of(etiqueta1, etiqueta2, etiqueta1));
        if (tipo.equals("lugar")) { data.put("ciudad", "Santa Cruz"); data.put("direccion", "Calle de prueba 12"); data.put("horario", "Lunes 10:00 a 18:00"); }
        else { data.put("inicioEn", "2027-01-20T14:00:00Z"); data.put("finEn", "2027-01-20T16:00:00Z"); data.put("modalidad", "presencial"); data.put("ubicacion", "Sala de prueba"); }
        return data;
    }
    private long crear(MockHttpSession s, Map<String,Object> data) throws Exception {
        String body = escribir(post("/api/v1/publicaciones"), s, data).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body,"$.id")).longValue();
    }
    private ResultActions inscribir(MockHttpSession s, long id) throws Exception { return escribir(post("/api/v1/inscripciones"), s, Map.of("idPublicacion", id)); }
    private long cuenta(String correo, TipoCuenta tipo) { return cuentas.registrar("Persona", null, correo, "Segura123!", tipo, tipo == TipoCuenta.EMPRESA ? "Empresa" : null).id(); }
    private MockHttpSession sesion(String correo) {
        var s = new MockHttpSession();
        var principal = cuentas.loadUserByUsername(correo);
        s.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                new SecurityContextImpl(UsernamePasswordAuthenticationToken.authenticated(principal, null, principal.getAuthorities())));
        return s;
    }
    private ResultActions escribir(MockHttpServletRequestBuilder request, MockHttpSession s, Object data) throws Exception {
        var result = mvc.perform(get("/api/v1/auth/csrf").session(s)).andReturn();
        var token = (CsrfToken) result.getRequest().getAttribute(CsrfToken.class.getName());
        request.session(s).header(token.getHeaderName(), token.getToken());
        if (data != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data));
        return mvc.perform(request);
    }
}
