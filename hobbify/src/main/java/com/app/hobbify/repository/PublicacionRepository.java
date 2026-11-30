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

import com.app.hobbify.model.CategoriaItem;
import com.app.hobbify.model.CrearPublicacionRequest;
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
                   l.direccion, l.zona, l.latitud, l.longitud, l.capacidad, l.horario,
                   COALESCE(t.id_lugar, ch.id_lugar) AS id_lugar,
                   COALESCE(t.inicio_en, ch.inicio_en) AS inicio_en,
                   COALESCE(t.fin_en, ch.fin_en) AS fin_en,
                   COALESCE(t.modalidad, ch.modalidad) AS modalidad,
                   COALESCE(t.ubicacion, ch.ubicacion) AS ubicacion,
                   COALESCE(t.enlace_en_linea, ch.enlace_en_linea) AS enlace_en_linea,
                   t.nivel, ch.ponente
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
        StringBuilder sql = new StringBuilder(SELECT_BASE).append("WHERE p.estado = 'publicada'");
        Map<String, Object> params = new HashMap<>();

        if (q != null && !q.isBlank()) {
            sql.append(" AND (p.titulo ILIKE :q OR p.descripcion ILIKE :q OR e.nombre_comercial ILIKE :q)");
            params.put("q", "%" + q.trim() + "%");
        }
        if (tipo != null && !tipo.isBlank()) {
            sql.append(" AND p.tipo = :tipo");
            params.put("tipo", tipo.trim());
        }
        if (categoriaId != null) {
            sql.append("""
                     AND EXISTS (
                        SELECT 1 FROM public.publicacion_categoria pc
                        WHERE pc.id_publicacion = p.id_publicacion AND pc.id_categoria = :categoriaId)
                    """);
            params.put("categoriaId", categoriaId);
        }
        if ("gratis".equalsIgnoreCase(precio)) {
            sql.append(" AND p.precio = 0");
        } else if ("pago".equalsIgnoreCase(precio)) {
            sql.append(" AND p.precio > 0");
        }
        if (ciudad != null && !ciudad.isBlank()) {
            sql.append("""
                     AND (COALESCE(l.ciudad, lt.ciudad) ILIKE :ciudad
                          OR COALESCE(t.ubicacion, ch.ubicacion) ILIKE :ciudad)
                    """);
            params.put("ciudad", "%" + ciudad.trim() + "%");
        }
        if (destacada != null) {
            sql.append(" AND p.destacada = :destacada");
            params.put("destacada", destacada);
        }

        sql.append(" ORDER BY p.destacada DESC, p.publicada_en DESC, p.id_publicacion DESC");
        return ejecutarConsulta(sql.toString(), params);
    }

    public Optional<PublicacionDetalle> buscarPorId(long idPublicacion) {
        List<PublicacionDetalle> resultado = ejecutarConsulta(
                SELECT_BASE + "WHERE p.id_publicacion = :idPublicacion",
                Map.of("idPublicacion", idPublicacion));
        return resultado.stream().findFirst();
    }

    public List<PublicacionDetalle> listarPorEmpresa(long idEmpresa) {
        return ejecutarConsulta(
                SELECT_BASE + "WHERE p.id_empresa = :idEmpresa ORDER BY p.creada_en DESC, p.id_publicacion DESC",
                Map.of("idEmpresa", idEmpresa));
    }

    public List<PublicacionDetalle> listarFavoritas(long idUsuario) {
        return ejecutarConsulta(
                SELECT_BASE + """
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
                List.of())).list();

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
                    categoriasPorPub.getOrDefault(p.id(), List.of())));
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
