package com.app.hobbify.repository;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.app.hobbify.model.EmpresaSeguidaItem;
import com.app.hobbify.model.NotificacionItem;

@Repository
public class ActividadRepository {

    private final JdbcClient jdbc;

    ActividadRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void agregarFavorito(long idUsuario, long idPublicacion) {
        jdbc.sql("""
                INSERT INTO public.favoritos (id_usuario, id_publicacion)
                VALUES (:idUsuario, :idPublicacion)
                ON CONFLICT DO NOTHING
                """)
                .param("idUsuario", idUsuario)
                .param("idPublicacion", idPublicacion)
                .update();
    }

    public void quitarFavorito(long idUsuario, long idPublicacion) {
        jdbc.sql("""
                DELETE FROM public.favoritos
                WHERE id_usuario = :idUsuario AND id_publicacion = :idPublicacion
                """)
                .param("idUsuario", idUsuario)
                .param("idPublicacion", idPublicacion)
                .update();
    }

    public List<EmpresaSeguidaItem> listarSeguidos(long idUsuario) {
        return jdbc.sql("""
                SELECT e.id_usuario, e.nombre_comercial, e.descripcion, e.color_principal, s.seguido_en
                FROM public.seguidos s
                JOIN public.empresas e ON e.id_usuario = s.id_empresa
                JOIN public.usuarios u ON u.id_usuario = e.id_usuario
                WHERE s.id_usuario = :idUsuario AND u.estado = 'activo'
                ORDER BY s.seguido_en DESC
                """)
                .param("idUsuario", idUsuario)
                .query((rs, row) -> new EmpresaSeguidaItem(
                        rs.getLong("id_usuario"),
                        rs.getString("nombre_comercial"),
                        rs.getString("descripcion"),
                        rs.getString("color_principal"),
                        rs.getObject("seguido_en", OffsetDateTime.class)))
                .list();
    }

    public void seguirEmpresa(long idUsuario, long idEmpresa) {
        jdbc.sql("""
                INSERT INTO public.seguidos (id_usuario, id_empresa)
                VALUES (:idUsuario, :idEmpresa)
                ON CONFLICT DO NOTHING
                """)
                .param("idUsuario", idUsuario)
                .param("idEmpresa", idEmpresa)
                .update();
    }

    public void dejarDeSeguirEmpresa(long idUsuario, long idEmpresa) {
        jdbc.sql("""
                DELETE FROM public.seguidos
                WHERE id_usuario = :idUsuario AND id_empresa = :idEmpresa
                """)
                .param("idUsuario", idUsuario)
                .param("idEmpresa", idEmpresa)
                .update();
    }

    public List<NotificacionItem> listarNotificaciones(long idUsuario) {
        return jdbc.sql("""
                SELECT id_notificacion, id_publicacion, titulo, mensaje, leida, creada_en
                FROM public.notificaciones
                WHERE id_usuario = :idUsuario
                ORDER BY creada_en DESC, id_notificacion DESC
                """)
                .param("idUsuario", idUsuario)
                .query((rs, row) -> new NotificacionItem(
                        rs.getLong("id_notificacion"),
                        rs.getObject("id_publicacion", Long.class),
                        rs.getString("titulo"),
                        rs.getString("mensaje"),
                        rs.getBoolean("leida"),
                        rs.getObject("creada_en", OffsetDateTime.class)))
                .list();
    }

    public boolean marcarNotificacionLeida(long idNotificacion, long idUsuario) {
        return jdbc.sql("""
                UPDATE public.notificaciones
                SET leida = true
                WHERE id_notificacion = :idNotificacion AND id_usuario = :idUsuario
                """)
                .param("idNotificacion", idNotificacion)
                .param("idUsuario", idUsuario)
                .update() > 0;
    }
}
