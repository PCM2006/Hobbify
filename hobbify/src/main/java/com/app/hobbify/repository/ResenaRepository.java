package com.app.hobbify.repository;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.app.hobbify.model.ResenaItem;

@Repository
public class ResenaRepository {

    private final JdbcClient jdbc;

    ResenaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<ResenaItem> listarPorPublicacion(long idPublicacion) {
        return jdbc.sql("""
                SELECT r.id_inscripcion, u.nombre, r.puntuacion, r.comentario, r.creada_en
                FROM public.resenas r
                JOIN public.inscripciones i ON i.id_inscripcion = r.id_inscripcion
                JOIN public.usuarios u ON u.id_usuario = i.id_usuario
                JOIN public.publicaciones p ON p.id_publicacion = i.id_publicacion
                WHERE i.id_publicacion = :idPublicacion AND p.estado = 'publicada'
                ORDER BY r.creada_en DESC
                """)
                .param("idPublicacion", idPublicacion)
                .query((rs, row) -> new ResenaItem(
                        rs.getLong("id_inscripcion"),
                        rs.getString("nombre"),
                        rs.getShort("puntuacion"),
                        rs.getString("comentario"),
                        rs.getObject("creada_en", OffsetDateTime.class)))
                .list();
    }

    public boolean inscripcionPerteneceAUsuario(long idInscripcion, long idUsuario) {
        return jdbc.sql("""
                SELECT count(*)
                FROM public.inscripciones
                WHERE id_inscripcion = :idInscripcion AND id_usuario = :idUsuario
                """)
                .param("idInscripcion", idInscripcion)
                .param("idUsuario", idUsuario)
                .query(Long.class)
                .single() > 0;
    }

    public ResenaItem crear(long idInscripcion, short puntuacion, String comentario) {
        jdbc.sql("""
                INSERT INTO public.resenas (id_inscripcion, puntuacion, comentario)
                VALUES (:idInscripcion, :puntuacion, :comentario)
                """)
                .param("idInscripcion", idInscripcion)
                .param("puntuacion", puntuacion)
                .param("comentario", comentario, Types.VARCHAR)
                .update();

        return jdbc.sql("""
                SELECT r.id_inscripcion, u.nombre, r.puntuacion, r.comentario, r.creada_en
                FROM public.resenas r
                JOIN public.inscripciones i ON i.id_inscripcion = r.id_inscripcion
                JOIN public.usuarios u ON u.id_usuario = i.id_usuario
                WHERE r.id_inscripcion = :idInscripcion
                """)
                .param("idInscripcion", idInscripcion)
                .query((rs, row) -> new ResenaItem(
                        rs.getLong("id_inscripcion"),
                        rs.getString("nombre"),
                        rs.getShort("puntuacion"),
                        rs.getString("comentario"),
                        rs.getObject("creada_en", OffsetDateTime.class)))
                .single();
    }
}
