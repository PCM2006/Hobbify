package com.app.hobbify.repository;

import java.util.List;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.app.hobbify.model.CategoriaItem;

@Repository
public class CategoriaRepository {

    private static final RowMapper<CategoriaItem> CATEGORIA_MAPPER = (rs, row) -> new CategoriaItem(
            rs.getLong("id_categoria"),
            rs.getObject("id_padre", Long.class),
            rs.getString("nombre"),
            rs.getString("descripcion"),
            rs.getString("icono"));

    private final JdbcClient jdbc;

    CategoriaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<CategoriaItem> listarTodas() {
        return jdbc.sql("""
                SELECT id_categoria, id_padre, nombre, descripcion, icono
                FROM public.categorias
                ORDER BY id_padre NULLS FIRST, nombre
                """)
                .query(CATEGORIA_MAPPER)
                .list();
    }

    public List<CategoriaItem> listarPorUsuario(long idUsuario) {
        return jdbc.sql("""
                SELECT c.id_categoria, c.id_padre, c.nombre, c.descripcion, c.icono
                FROM public.categorias c
                JOIN public.usuario_categoria uc ON uc.id_categoria = c.id_categoria
                WHERE uc.id_usuario = :idUsuario
                ORDER BY c.nombre
                """)
                .param("idUsuario", idUsuario)
                .query(CATEGORIA_MAPPER)
                .list();
    }

    public void reemplazarIntereses(long idUsuario, List<Long> categoriaIds) {
        jdbc.sql("DELETE FROM public.usuario_categoria WHERE id_usuario = :idUsuario")
                .param("idUsuario", idUsuario)
                .update();

        for (Long idCategoria : categoriaIds) {
            if (idCategoria == null) {
                continue;
            }
            jdbc.sql("""
                    INSERT INTO public.usuario_categoria (id_usuario, id_categoria)
                    VALUES (:idUsuario, :idCategoria)
                    ON CONFLICT DO NOTHING
                    """)
                    .param("idUsuario", idUsuario)
                    .param("idCategoria", idCategoria)
                    .update();
        }
    }
}
