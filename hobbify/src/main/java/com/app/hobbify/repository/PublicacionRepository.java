package com.app.hobbify.repository;

import java.math.BigDecimal;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.app.hobbify.model.BusquedaRequest;
import com.app.hobbify.model.CategoriaItem;
import com.app.hobbify.model.CrearPublicacionRequest;
import com.app.hobbify.model.Pagina;
import com.app.hobbify.model.PublicacionDetalle;

@Repository
public class PublicacionRepository {

    private static final String SELECT_BASE = """
            SELECT p.id_publicacion, p.id_empresa, e.nombre_comercial, p.tipo, p.titulo, p.descripcion,
                   p.imagen_url, p.destacada, p.estado, p.inscripcion, p.cupo_maximo,
                   (SELECT count(*) FROM public.inscripciones i
                    WHERE i.id_publicacion = p.id_publicacion
                      AND (i.estado = 'confirmada'
                           OR (i.estado = 'pendiente_pago' AND EXISTS (
                               SELECT 1 FROM public.pagos pg
                               WHERE pg.id_inscripcion = i.id_inscripcion AND pg.estado = 'pendiente')))) AS cupos_ocupados,
                   p.precio, p.moneda, p.creada_en, p.publicada_en,
                   COALESCE(l.ciudad, lt.ciudad) AS ciudad,
                   COALESCE(l.direccion, lt.direccion) AS direccion,
                   COALESCE(l.zona, lt.zona) AS zona,
                   COALESCE(l.latitud, lt.latitud) AS latitud,
                   COALESCE(l.longitud, lt.longitud) AS longitud, l.capacidad, l.horario,
                   COALESCE(t.id_lugar, ch.id_lugar) AS id_lugar,
                   COALESCE(t.inicio_en, ch.inicio_en) AS inicio_en,
                   COALESCE(t.fin_en, ch.fin_en) AS fin_en,
                   COALESCE(t.modalidad, ch.modalidad) AS modalidad,
                   COALESCE(t.ubicacion, ch.ubicacion) AS ubicacion,
                   COALESCE(t.enlace_en_linea, ch.enlace_en_linea) AS enlace_en_linea,
                   t.nivel, ch.ponente,
                   (SELECT count(*) FROM public.visitas_publicacion v WHERE v.id_publicacion = p.id_publicacion) AS visitas
            """;

    private static final String FROM_BASE = """
            FROM public.publicaciones p
            JOIN public.empresas e ON e.id_usuario = p.id_empresa
            LEFT JOIN public.lugares l ON l.id_publicacion = p.id_publicacion
            LEFT JOIN public.talleres t ON t.id_publicacion = p.id_publicacion
            LEFT JOIN public.charlas ch ON ch.id_publicacion = p.id_publicacion
            LEFT JOIN public.lugares lt ON lt.id_publicacion = COALESCE(t.id_lugar, ch.id_lugar)
            """;

    private final JdbcClient jdbc;

    PublicacionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<PublicacionDetalle> listarPublicadas(String q, String tipo, Long categoriaId,
                                                     String precio, String ciudad, Boolean destacada) {
        BusquedaRequest filtros = new BusquedaRequest(q, null, null, tipo, categoriaId,
                precio, ciudad, destacada, null, null, null);
        ConsultaBusqueda consulta = prepararBusqueda(filtros);
        return ejecutarConsulta(SELECT_BASE + FROM_BASE + consulta.where() + consulta.orden(), consulta.params());
    }

    public Pagina<PublicacionDetalle> buscar(BusquedaRequest filtros) {
        ConsultaBusqueda consulta = prepararBusqueda(filtros);
        long total = jdbc.sql("SELECT count(*) " + FROM_BASE + consulta.where())
                .params(consulta.params()).query(Long.class).single();
        Map<String, Object> params = new HashMap<>(consulta.params());
        params.put("limit", filtros.size());
        params.put("offset", (long) filtros.page() * filtros.size());
        List<PublicacionDetalle> contenido = ejecutarConsulta(
                SELECT_BASE + FROM_BASE + consulta.where() + consulta.orden() + " LIMIT :limit OFFSET :offset", params);
        return Pagina.de(contenido, filtros.page(), filtros.size(), total);
    }

    private ConsultaBusqueda prepararBusqueda(BusquedaRequest filtros) {
        StringBuilder sql = new StringBuilder(" WHERE p.estado = 'publicada'");
        Map<String, Object> params = new HashMap<>();
        String orden = " ORDER BY p.destacada DESC, p.publicada_en DESC, p.id_publicacion DESC";

        if (filtros.q() != null) {
            agregarTexto(params, "q", filtros.q());
            sql.append(" AND (").append(coincidencia("p.titulo", "q"))
                    .append(" OR public.unaccent(p.descripcion) ILIKE public.unaccent(:qPatron) ESCAPE '!'")
                    .append(" OR ").append(coincidencia("e.nombre_comercial", "q"))
                    .append(" OR ").append(coincidenciaEtiqueta("q")).append(")");
            orden = """
                     ORDER BY GREATEST(
                        public.word_similarity(public.unaccent(:q), public.unaccent(p.titulo)),
                        public.word_similarity(public.unaccent(:q), public.unaccent(e.nombre_comercial)),
                        COALESCE((SELECT max(public.word_similarity(public.unaccent(:q), public.unaccent(c.nombre)))
                                  FROM public.publicacion_categoria pc
                                  JOIN public.categorias c ON c.id_categoria = pc.id_categoria
                                  WHERE pc.id_publicacion = p.id_publicacion), 0)) DESC,
                        p.destacada DESC, p.publicada_en DESC, p.id_publicacion DESC
                    """;
        }
        if (filtros.nombre() != null) {
            agregarTexto(params, "nombre", filtros.nombre());
            sql.append(" AND ").append(coincidencia("p.titulo", "nombre"));
        }
        for (int i = 0; i < filtros.etiquetas().size(); i++) {
            String clave = "etiqueta" + i;
            agregarTexto(params, clave, filtros.etiquetas().get(i));
            sql.append(" AND ").append(coincidenciaEtiqueta(clave));
        }
        if (filtros.tipo() != null) {
            sql.append(" AND p.tipo = :tipo");
            params.put("tipo", filtros.tipo());
        }
        if (filtros.categoriaId() != null) {
            sql.append("""
                     AND EXISTS (
                        SELECT 1 FROM public.publicacion_categoria pc
                        WHERE pc.id_publicacion = p.id_publicacion AND pc.id_categoria = :categoriaId)
                    """);
            params.put("categoriaId", filtros.categoriaId());
        }
        if ("gratis".equals(filtros.precio())) {
            sql.append(" AND p.precio = 0");
        } else if ("pago".equals(filtros.precio())) {
            sql.append(" AND p.precio > 0");
        }
        if (filtros.ciudad() != null) {
            sql.append("""
                     AND (public.unaccent(COALESCE(l.ciudad, lt.ciudad)) ILIKE public.unaccent(:ciudad) ESCAPE '!'
                          OR public.unaccent(COALESCE(t.ubicacion, ch.ubicacion)) ILIKE public.unaccent(:ciudad) ESCAPE '!')
                    """);
            params.put("ciudad", patron(filtros.ciudad()));
        }
        if (filtros.destacada() != null) {
            sql.append(" AND p.destacada = :destacada");
            params.put("destacada", filtros.destacada());
        }
        if (filtros.modalidad() != null) {
            sql.append(" AND COALESCE(t.modalidad, ch.modalidad) = :modalidad");
            params.put("modalidad", filtros.modalidad());
        }
        return new ConsultaBusqueda(sql.toString(), orden, params);
    }

    private static String coincidencia(String columna, String clave) {
        return "(public.unaccent(" + columna + ") ILIKE public.unaccent(:" + clave + "Patron) ESCAPE '!'"
                + " OR (length(:" + clave + ") >= 3 AND public.word_similarity(public.unaccent(:"
                + clave + "), public.unaccent(" + columna + ")) >= 0.5))";
    }

    private static String coincidenciaEtiqueta(String clave) {
        return "EXISTS (SELECT 1 FROM public.publicacion_categoria pc"
                + " JOIN public.categorias c ON c.id_categoria = pc.id_categoria"
                + " WHERE pc.id_publicacion = p.id_publicacion AND " + coincidencia("c.nombre", clave) + ")";
    }

    private static void agregarTexto(Map<String, Object> params, String clave, String texto) {
        params.put(clave, texto);
        params.put(clave + "Patron", patron(texto));
    }

    private static String patron(String texto) {
        return "%" + texto.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }

    private record ConsultaBusqueda(String where, String orden, Map<String, Object> params) {}

    public Optional<PublicacionDetalle> buscarPorId(long idPublicacion) {
        List<PublicacionDetalle> resultado = ejecutarConsulta(
                SELECT_BASE + FROM_BASE + "WHERE p.id_publicacion = :idPublicacion",
                Map.of("idPublicacion", idPublicacion));
        return resultado.stream().findFirst();
    }

    public Optional<PublicacionDetalle> buscarPublicadaPorId(long idPublicacion) {
        return ejecutarConsulta(SELECT_BASE + FROM_BASE
                + "WHERE p.id_publicacion = :id AND p.estado = 'publicada'", Map.of("id", idPublicacion))
                .stream().findFirst();
    }

    public List<PublicacionDetalle> listarPublicadasPorEmpresa(long idEmpresa) {
        return ejecutarConsulta(SELECT_BASE + FROM_BASE
                + "WHERE p.id_empresa = :id AND p.estado = 'publicada' ORDER BY p.publicada_en DESC, p.id_publicacion DESC",
                Map.of("id", idEmpresa));
    }

    public List<PublicacionDetalle> listarPorEmpresa(long idEmpresa) {
        return ejecutarConsulta(
                SELECT_BASE + FROM_BASE + "WHERE p.id_empresa = :idEmpresa ORDER BY p.creada_en DESC, p.id_publicacion DESC",
                Map.of("idEmpresa", idEmpresa));
    }

    public List<PublicacionDetalle> listarFavoritas(long idUsuario) {
        return ejecutarConsulta(
                SELECT_BASE + FROM_BASE + """
                        JOIN public.favoritos f ON f.id_publicacion = p.id_publicacion
                        WHERE f.id_usuario = :idUsuario AND p.estado = 'publicada'
                        ORDER BY f.guardado_en DESC
                        """,
                Map.of("idUsuario", idUsuario));
    }

    public long crearPublicacion(long idEmpresa, CrearPublicacionRequest req) {
        String estado = req.estado() != null ? req.estado() : "publicada";
        String inscripcion = req.inscripcion() != null
                ? req.inscripcion()
                : ("lugar".equals(req.tipo()) ? "no_aplica" : "abierta");
        BigDecimal precio = req.precio() != null ? req.precio() : BigDecimal.ZERO;
        String moneda = req.moneda() != null ? req.moneda() : "BOB";
        OffsetDateTime publicadaEn = "publicada".equals(estado) ? OffsetDateTime.now() : null;

        long idPublicacion = jdbc.sql("""
                INSERT INTO public.publicaciones (
                    id_empresa, tipo, titulo, descripcion, imagen_url, destacada,
                    estado, inscripcion, cupo_maximo, precio, moneda, publicada_en
                ) VALUES (
                    :idEmpresa, :tipo, :titulo, :descripcion, :imagenUrl, :destacada,
                    :estado, :inscripcion, :cupoMaximo, :precio, :moneda, :publicadaEn
                )
                RETURNING id_publicacion
                """)
                .param("idEmpresa", idEmpresa)
                .param("tipo", req.tipo())
                .param("titulo", req.titulo())
                .param("descripcion", req.descripcion())
                .param("imagenUrl", req.imagenUrl(), Types.VARCHAR)
                .param("destacada", Boolean.TRUE.equals(req.destacada()))
                .param("estado", estado)
                .param("inscripcion", inscripcion)
                .param("cupoMaximo", req.cupoMaximo(), Types.INTEGER)
                .param("precio", precio)
                .param("moneda", moneda)
                .param("publicadaEn", publicadaEn, Types.TIMESTAMP_WITH_TIMEZONE)
                .query(Long.class)
                .single();

        switch (req.tipo()) {
            case "lugar" -> jdbc.sql("""
                    INSERT INTO public.lugares (
                        id_publicacion, ciudad, direccion, zona, latitud, longitud, capacidad, horario
                    ) VALUES (
                        :idPublicacion, :ciudad, :direccion, :zona, :latitud, :longitud, :capacidad, :horario
                    )
                    """)
                    .param("idPublicacion", idPublicacion)
                    .param("ciudad", req.ciudad())
                    .param("direccion", req.direccion())
                    .param("zona", req.zona(), Types.VARCHAR)
                    .param("latitud", req.latitud(), Types.NUMERIC)
                    .param("longitud", req.longitud(), Types.NUMERIC)
                    .param("capacidad", req.capacidad(), Types.INTEGER)
                    .param("horario", req.horario(), Types.VARCHAR)
                    .update();
            case "taller" -> jdbc.sql("""
                    INSERT INTO public.talleres (
                        id_publicacion, id_lugar, inicio_en, fin_en, modalidad, ubicacion, enlace_en_linea, nivel
                    ) VALUES (
                        :idPublicacion, :idLugar, :inicioEn, :finEn, :modalidad, :ubicacion, :enlaceEnLinea, :nivel
                    )
                    """)
                    .param("idPublicacion", idPublicacion)
                    .param("idLugar", req.idLugar(), Types.BIGINT)
                    .param("inicioEn", req.inicioEn(), Types.TIMESTAMP_WITH_TIMEZONE)
                    .param("finEn", req.finEn(), Types.TIMESTAMP_WITH_TIMEZONE)
                    .param("modalidad", req.modalidad())
                    .param("ubicacion", req.ubicacion(), Types.VARCHAR)
                    .param("enlaceEnLinea", req.enlaceEnLinea(), Types.VARCHAR)
                    .param("nivel", req.nivel(), Types.VARCHAR)
                    .update();
            case "charla" -> jdbc.sql("""
                    INSERT INTO public.charlas (
                        id_publicacion, id_lugar, inicio_en, fin_en, modalidad, ubicacion, enlace_en_linea, ponente
                    ) VALUES (
                        :idPublicacion, :idLugar, :inicioEn, :finEn, :modalidad, :ubicacion, :enlaceEnLinea, :ponente
                    )
                    """)
                    .param("idPublicacion", idPublicacion)
                    .param("idLugar", req.idLugar(), Types.BIGINT)
                    .param("inicioEn", req.inicioEn(), Types.TIMESTAMP_WITH_TIMEZONE)
                    .param("finEn", req.finEn(), Types.TIMESTAMP_WITH_TIMEZONE)
                    .param("modalidad", req.modalidad())
                    .param("ubicacion", req.ubicacion(), Types.VARCHAR)
                    .param("enlaceEnLinea", req.enlaceEnLinea(), Types.VARCHAR)
                    .param("ponente", req.ponente(), Types.VARCHAR)
                    .update();
            default -> throw new IllegalArgumentException("Tipo de publicación inválido");
        }

        if (req.categoriaIds() != null) {
            for (Long idCategoria : req.categoriaIds()) {
                if (idCategoria == null) {
                    continue;
                }
                jdbc.sql("""
                        INSERT INTO public.publicacion_categoria (id_publicacion, id_categoria)
                        VALUES (:idPublicacion, :idCategoria)
                        ON CONFLICT DO NOTHING
                        """)
                        .param("idPublicacion", idPublicacion)
                        .param("idCategoria", idCategoria)
                        .update();
            }
        }
        return idPublicacion;
    }

    private List<PublicacionDetalle> ejecutarConsulta(String sql, Map<String, Object> params) {
        var spec = jdbc.sql(sql);
        for (var entry : params.entrySet()) {
            spec = spec.param(entry.getKey(), entry.getValue());
        }

        List<PublicacionDetalle> filas = spec.query((rs, row) -> new PublicacionDetalle(
                rs.getLong("id_publicacion"),
                rs.getLong("id_empresa"),
                rs.getString("nombre_comercial"),
                rs.getString("tipo"),
                rs.getString("titulo"),
                rs.getString("descripcion"),
                rs.getString("imagen_url"),
                rs.getBoolean("destacada"),
                rs.getString("estado"),
                rs.getString("inscripcion"),
                rs.getObject("cupo_maximo", Integer.class),
                rs.getLong("cupos_ocupados"),
                rs.getBigDecimal("precio"),
                rs.getString("moneda"),
                rs.getObject("creada_en", OffsetDateTime.class),
                rs.getObject("publicada_en", OffsetDateTime.class),
                rs.getString("ciudad"),
                rs.getString("direccion"),
                rs.getString("zona"),
                rs.getBigDecimal("latitud"),
                rs.getBigDecimal("longitud"),
                rs.getObject("capacidad", Integer.class),
                rs.getString("horario"),
                rs.getObject("id_lugar", Long.class),
                rs.getObject("inicio_en", OffsetDateTime.class),
                rs.getObject("fin_en", OffsetDateTime.class),
                rs.getString("modalidad"),
                rs.getString("ubicacion"),
                rs.getString("enlace_en_linea"),
                rs.getString("nivel"),
                rs.getString("ponente"),
                List.of(), rs.getLong("visitas"))).list();

        if (filas.isEmpty()) {
            return filas;
        }

        Map<Long, List<CategoriaItem>> categoriasPorPub = cargarCategorias(
                filas.stream().map(PublicacionDetalle::id).toList());

        List<PublicacionDetalle> completas = new ArrayList<>(filas.size());
        for (PublicacionDetalle p : filas) {
            completas.add(new PublicacionDetalle(
                    p.id(), p.idEmpresa(), p.nombreEmpresa(), p.tipo(), p.titulo(), p.descripcion(),
                    p.imagenUrl(), p.destacada(), p.estado(), p.inscripcion(), p.cupoMaximo(),
                    p.cuposOcupados(), p.precio(), p.moneda(), p.creadaEn(), p.publicadaEn(),
                    p.ciudad(), p.direccion(), p.zona(), p.latitud(), p.longitud(), p.capacidad(),
                    p.horario(), p.idLugar(), p.inicioEn(), p.finEn(), p.modalidad(), p.ubicacion(),
                    p.enlaceEnLinea(), p.nivel(), p.ponente(),
                    categoriasPorPub.getOrDefault(p.id(), List.of()), p.visitas()));
        }
        return completas;
    }

    private Map<Long, List<CategoriaItem>> cargarCategorias(List<Long> publicacionIds) {
        Map<Long, List<CategoriaItem>> mapa = new HashMap<>();
        jdbc.sql("""
                SELECT pc.id_publicacion, c.id_categoria, c.id_padre, c.nombre, c.descripcion, c.icono
                FROM public.publicacion_categoria pc
                JOIN public.categorias c ON c.id_categoria = pc.id_categoria
                WHERE pc.id_publicacion IN (:ids)
                ORDER BY c.nombre
                """)
                .param("ids", publicacionIds)
                .query(rs -> {
                    long idPub = rs.getLong("id_publicacion");
                    CategoriaItem cat = new CategoriaItem(
                            rs.getLong("id_categoria"),
                            rs.getObject("id_padre", Long.class),
                            rs.getString("nombre"),
                            rs.getString("descripcion"),
                            rs.getString("icono"));
                    mapa.computeIfAbsent(idPub, k -> new ArrayList<>()).add(cat);
                });
        return mapa;
    }
}
