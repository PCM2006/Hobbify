package com.app.hobbify.repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.app.hobbify.model.InscripcionItem;

@Repository
public class InscripcionRepository {

    private static final String SELECT_BASE = """
            SELECT i.id_inscripcion, i.id_publicacion, p.tipo, p.titulo,
                   p.id_empresa, e.nombre_comercial, i.estado, i.importe_acordado,
                   i.moneda, i.codigo_qr, i.creada_en, i.confirmada_en,
                   COALESCE(t.inicio_en, ch.inicio_en) AS inicio_en, l.horario
            FROM public.inscripciones i
            JOIN public.publicaciones p ON p.id_publicacion = i.id_publicacion
            JOIN public.empresas e ON e.id_usuario = p.id_empresa
            LEFT JOIN public.lugares l ON l.id_publicacion = p.id_publicacion
            LEFT JOIN public.talleres t ON t.id_publicacion = p.id_publicacion
            LEFT JOIN public.charlas ch ON ch.id_publicacion = p.id_publicacion
            """;

    private static final RowMapper<InscripcionItem> INSCRIPCION_MAPPER = (rs, row) -> new InscripcionItem(
            rs.getLong("id_inscripcion"),
            rs.getLong("id_publicacion"),
            rs.getString("tipo"),
            rs.getString("titulo"),
            rs.getLong("id_empresa"),
            rs.getString("nombre_comercial"),
            rs.getString("estado"),
            rs.getBigDecimal("importe_acordado"),
            rs.getString("moneda"),
            rs.getString("codigo_qr"),
            rs.getObject("creada_en", OffsetDateTime.class),
            rs.getObject("confirmada_en", OffsetDateTime.class),
            rs.getObject("inicio_en", OffsetDateTime.class),
            rs.getString("horario"));

    private final JdbcClient jdbc;

    InscripcionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<InscripcionItem> listarPorUsuario(long idUsuario) {
        return jdbc.sql(SELECT_BASE + """
                WHERE i.id_usuario = :idUsuario
                ORDER BY i.creada_en DESC, i.id_inscripcion DESC
                """)
                .param("idUsuario", idUsuario)
                .query(INSCRIPCION_MAPPER)
                .list();
    }

    public Optional<InscripcionItem> buscarPorId(long idInscripcion) {
        return jdbc.sql(SELECT_BASE + "WHERE i.id_inscripcion = :idInscripcion")
                .param("idInscripcion", idInscripcion)
                .query(INSCRIPCION_MAPPER)
                .optional();
    }

    public boolean esPublicacionPropia(long idUsuario, long idPublicacion) {
        return jdbc.sql("""
                SELECT EXISTS (
                    SELECT 1 FROM public.publicaciones
                    WHERE id_publicacion = :idPublicacion AND id_empresa = :idUsuario
                )
                """)
                .param("idPublicacion", idPublicacion)
                .param("idUsuario", idUsuario)
                .query(Boolean.class)
                .single();
    }

    public long crear(long idUsuario, long idPublicacion) {
        return jdbc.sql("""
                INSERT INTO public.inscripciones (id_usuario, id_publicacion, importe_acordado)
                VALUES (:idUsuario, :idPublicacion, 0)
                RETURNING id_inscripcion
                """)
                .param("idUsuario", idUsuario)
                .param("idPublicacion", idPublicacion)
                .query(Long.class)
                .single();
    }

    public boolean cancelar(long idInscripcion, long idUsuario) {
        return jdbc.sql("""
                UPDATE public.inscripciones
                SET estado = 'cancelada'
                WHERE id_inscripcion = :idInscripcion
                  AND id_usuario = :idUsuario
                  AND estado <> 'cancelada'
                """)
                .param("idInscripcion", idInscripcion)
                .param("idUsuario", idUsuario)
                .update() > 0;
    }
}
