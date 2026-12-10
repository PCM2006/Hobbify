package com.app.hobbify;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BusquedaIntegrationTests {

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PlatformTransactionManager transactionManager;

    @Value("${local.server.port}")
    int port;

    long empresa;
    long etiqueta;
    long segundaEtiqueta;
    long porNombre;
    long porEtiqueta;
    long otraPublicacion;

    @BeforeEach
    void prepararDatos() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            empresa = jdbc.queryForObject("""
                    INSERT INTO public.usuarios (nombre, correo, contrasena_hash)
                    VALUES ('Prueba búsqueda', ?, 'sin-login') RETURNING id_usuario
                    """, Long.class, UUID.randomUUID() + "@busqueda.test");
            jdbc.update("INSERT INTO public.empresas (id_usuario, nombre_comercial) VALUES (?, 'Organizador de prueba')", empresa);
            etiqueta = jdbc.queryForObject("INSERT INTO public.categorias (nombre) VALUES (?) RETURNING id_categoria",
                    Long.class, "cerámica-" + UUID.randomUUID());
            segundaEtiqueta = jdbc.queryForObject("INSERT INTO public.categorias (nombre) VALUES (?) RETURNING id_categoria",
                    Long.class, "artesania-" + UUID.randomUUID());
            porNombre = crearLugar("Cerámica inicial", "publicada", 0, false, "La Paz");
            porEtiqueta = crearLugar("Manos creativas", "publicada", 25, true, "La Paz");
            otraPublicacion = crearLugar("Ajedrez competitivo", "publicada", 0, false, "Sucre");
            long borrador = crearLugar("Ceramica privada", "borrador", 0, false, "La Paz");
            long archivada = crearLugar("Ceramica antigua", "archivada", 0, false, "La Paz");
            for (long id : List.of(porEtiqueta, borrador, archivada)) {
                jdbc.update("INSERT INTO public.publicacion_categoria VALUES (?, ?)", id, etiqueta);
            }
            jdbc.update("INSERT INTO public.publicacion_categoria VALUES (?, ?)", porEtiqueta, segundaEtiqueta);
        });
    }

    @AfterEach
    void limpiarDatos() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            jdbc.update("DELETE FROM public.publicaciones WHERE id_empresa = ?", empresa);
            jdbc.update("DELETE FROM public.usuarios WHERE id_usuario = ?", empresa);
            jdbc.update("DELETE FROM public.categorias WHERE id_categoria IN (?, ?)", etiqueta, segundaEtiqueta);
        });
    }

    @Test
    void encuentraNombreYEtiquetasSinDuplicarNiMostrarBorradores() {
        Map<?, ?> resultado = buscar("q=ceramica");
        assertThat(ids(resultado)).containsExactly(porEtiqueta, porNombre);
        assertThat(total(resultado)).isEqualTo(2);
        assertThat(((List<?>) contenido(resultado).getFirst().get("categorias"))).hasSize(2);
    }

    @Test
    void toleraErroresDeEscrituraEnNombreYEtiquetas() {
        assertThat(ids(buscar("q=ceramca"))).containsExactlyInAnyOrder(porNombre, porEtiqueta);
        assertThat(ids(buscar("nombre=ceramca"))).containsExactly(porNombre);
        assertThat(ids(buscar("etiquetas=ceramca"))).containsExactly(porEtiqueta);
        assertThat(ids(buscar("q=cer%C3%A1mica"))).containsExactlyInAnyOrder(porNombre, porEtiqueta);
    }

    @Test
    void combinaFiltrosYExigeTodasLasEtiquetas() {
        assertThat(ids(buscar("q=ceramica&tipo=lugar&precio=pago&ciudad=La%20Paz&destacada=true"
                + "&categoriaId=" + etiqueta + "&etiquetas=ceramica&etiquetas=artesania")))
                .containsExactly(porEtiqueta);
        assertThat(ids(buscar("etiquetas=ceramica&etiquetas=ajedrez"))).isEmpty();
        assertThat(ids(buscar("nombre=Manos&precio=gratis"))).isEmpty();
        assertThat(ids(buscar("tipo=lugar&modalidad=virtual"))).isEmpty();
    }

    @Test
    void paginaConTotalYOrdenEstable() {
        Map<?, ?> primera = buscar("q=ceramica&page=0&size=1");
        Map<?, ?> segunda = buscar("q=ceramica&page=1&size=1");
        assertThat(ids(primera)).containsExactly(porEtiqueta);
        assertThat(ids(segunda)).containsExactly(porNombre);
        assertThat(total(primera)).isEqualTo(2);
        assertThat(((Number) primera.get("totalPages")).longValue()).isEqualTo(2);
        assertThat(primera.get("first")).isEqualTo(true);
        assertThat(primera.get("last")).isEqualTo(false);
        assertThat(segunda.get("first")).isEqualTo(false);
        assertThat(segunda.get("last")).isEqualTo(true);
        Map<?, ?> fueraDeRango = buscar("q=ceramica&page=20&size=1");
        assertThat(ids(fueraDeRango)).isEmpty();
        assertThat(total(fueraDeRango)).isEqualTo(2);
        assertThat(fueraDeRango.get("last")).isEqualTo(true);
    }

    @Test
    void aplicaValoresPredeterminadosYNormalizaTexto() {
        Map<?, ?> resultado = buscar("nombre=%20CERAMICA%20&tipo=%20LUGAR%20");
        assertThat(ids(resultado)).containsExactly(porNombre);
        assertThat(((Number) resultado.get("page")).intValue()).isZero();
        assertThat(((Number) resultado.get("size")).intValue()).isEqualTo(9);
        assertThat(ids(buscar("q=%20%20&categoriaId=" + etiqueta))).containsExactly(porEtiqueta);
    }

    @Test
    void trataComodinesComoTextoLiteral() {
        for (String texto : List.of("%25", "_", "%27%20OR%201=1--")) {
            assertThat(ids(buscar("q=" + texto))).isEmpty();
        }
        Map<?, ?> vacia = buscar("q=zzzzsincoincidencias");
        assertThat(total(vacia)).isZero();
        assertThat(((Number) vacia.get("totalPages")).longValue()).isZero();
        assertThat(vacia.get("first")).isEqualTo(true);
        assertThat(vacia.get("last")).isEqualTo(true);
    }

    @Test
    void filtraModalidadYCiudadDeTalleresYCharlas() {
        long[] eventos = new long[2];
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            eventos[0] = crearEvento("taller", "presencial", porNombre, null);
            eventos[1] = crearEvento("charla", "virtual", null, null);
        });
        assertThat(ids(buscar("tipo=taller&modalidad=presencial&ciudad=La%20Paz")))
                .containsExactly(eventos[0]);
        assertThat(ids(buscar("tipo=charla&modalidad=virtual"))).containsExactly(eventos[1]);
        assertThat(ids(buscar("tipo=charla&modalidad=virtual&ciudad=La%20Paz"))).isEmpty();
        jdbc.update("UPDATE public.talleres SET id_lugar = NULL, ubicacion = 'Cochabamba' WHERE id_publicacion = ?", eventos[0]);
        assertThat(ids(buscar("tipo=taller&ciudad=Cochabamba"))).containsExactly(eventos[0]);
    }

    @Test
    void paginaConDesplazamientosGrandesSinDesbordar() {
        Map<?, ?> resultado = buscar("categoriaId=" + etiqueta + "&page=2147483647&size=100");
        assertThat(ids(resultado)).isEmpty();
        assertThat(total(resultado)).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"lugar", "taller", "charla"})
    void filtraCatalogoPorCadaTipoSinOtrosFiltros(String tipo) {
        long[] eventos = new long[2];
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            eventos[0] = crearEvento("taller", "presencial", porNombre, null);
            eventos[1] = crearEvento("charla", "virtual", null, null);
        });

        Map<?, ?> resultado = buscar("tipo=" + tipo);
        List<Long> esperados = switch (tipo) {
            case "lugar" -> List.of(porNombre, porEtiqueta, otraPublicacion);
            case "taller" -> List.of(eventos[0]);
            case "charla" -> List.of(eventos[1]);
            default -> throw new IllegalArgumentException(tipo);
        };
        assertThat(ids(resultado)).containsExactlyInAnyOrderElementsOf(esperados);
        assertThat(total(resultado)).isEqualTo(esperados.size());
        assertThat(contenido(resultado)).allSatisfy(item -> assertThat(item.get("tipo")).isEqualTo(tipo));
    }

    @Test
    void distribuyeVeinteResultadosEnPaginasDeNueveNueveYDos() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            for (int i = 0; i < 18; i++) {
                crearLugar("Ceramica sesión " + i, "publicada", 0, false, "La Paz");
            }
        });
        Map<?, ?> primera = buscar("q=ceramica");
        Map<?, ?> segunda = buscar("q=ceramica&page=1");
        Map<?, ?> tercera = buscar("q=ceramica&page=2");
        assertThat(ids(primera)).hasSize(9);
        assertThat(ids(segunda)).hasSize(9);
        assertThat(ids(tercera)).hasSize(2);
        assertThat(total(primera)).isEqualTo(20);
        assertThat(((Number) primera.get("totalPages")).longValue()).isEqualTo(3);
        assertThat(tercera.get("last")).isEqualTo(true);
        java.util.Set<Long> todos = new java.util.HashSet<>(ids(primera));
        todos.addAll(ids(segunda));
        todos.addAll(ids(tercera));
        assertThat(todos).hasSize(20);
    }

    @Test
    void mantieneBusquedaPorEtiquetasEnCatalogoAnterior() {
        List<?> resultado = cliente().get().uri("/api/v1/publicaciones?q=ceramica")
                .retrieve().body(List.class);
        assertThat(resultado).hasSize(2);
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "size=0", "size=101", "page=abc", "tipo=evento",
            "categoriaId=0", "precio=barato", "modalidad=remota", "destacada=quizas",
            "etiquetas=a,b,c,d,e,f,g,h,i,j,k"})
    void rechazaParametrosInvalidos(String parametros) {
        int estado = cliente().get().uri("/api/v1/busquedas?" + parametros)
                .exchange((request, response) -> response.getStatusCode().value());
        assertThat(estado).isEqualTo(400);
    }

    private long crearLugar(String titulo, String estado, int precio, boolean destacada, String ciudad) {
        long id = jdbc.queryForObject("""
                INSERT INTO public.publicaciones
                    (id_empresa, tipo, titulo, descripcion, estado, precio, moneda, destacada, publicada_en)
                VALUES (?, 'lugar', ?, 'Descripción de prueba', ?, ?, 'BOB', ?, '2026-12-01T12:00:00Z')
                RETURNING id_publicacion
                """, Long.class, empresa, titulo, estado, precio, destacada);
        jdbc.update("INSERT INTO public.lugares (id_publicacion, ciudad, direccion) VALUES (?, ?, 'Calle de prueba')",
                id, ciudad);
        return id;
    }

    private long crearEvento(String tipo, String modalidad, Long lugar, String ubicacion) {
        long id = jdbc.queryForObject("""
                INSERT INTO public.publicaciones (id_empresa, tipo, titulo, descripcion, estado, publicada_en)
                VALUES (?, ?, 'Actividad de prueba', 'Descripción', 'publicada', now()) RETURNING id_publicacion
                """, Long.class, empresa, tipo);
        // El nombre de tabla proviene exclusivamente de los dos tipos usados por esta prueba.
        String tabla = "taller".equals(tipo) ? "talleres" : "charlas";
        jdbc.update("INSERT INTO public." + tabla
                        + " (id_publicacion, modalidad, id_lugar, ubicacion, inicio_en, enlace_en_linea)"
                        + " VALUES (?, ?, ?, ?, now(), ?)",
                id, modalidad, lugar, ubicacion, "virtual".equals(modalidad) ? "https://example.com/sala" : null);
        return id;
    }

    private RestClient cliente() {
        return RestClient.create("http://localhost:" + port);
    }

    private Map<?, ?> buscar(String parametros) {
        // URI ya codificada: conservar los escapes de cada caso de prueba.
        return cliente().get().uri(java.net.URI.create("http://localhost:" + port + "/api/v1/busquedas?" + parametros))
                .retrieve().body(Map.class);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> contenido(Map<?, ?> resultado) {
        return (List<Map<String, Object>>) resultado.get("content");
    }

    private List<Long> ids(Map<?, ?> resultado) {
        return contenido(resultado).stream().map(item -> ((Number) item.get("id")).longValue()).toList();
    }

    private long total(Map<?, ?> resultado) {
        return ((Number) resultado.get("totalElements")).longValue();
    }
}
