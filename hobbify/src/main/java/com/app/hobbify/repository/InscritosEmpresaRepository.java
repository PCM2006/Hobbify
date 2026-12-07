package com.app.hobbify.repository;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.app.hobbify.model.InscripcionReporte;
import com.app.hobbify.model.InscritoEmpresaItem;

@Repository
public class InscritosEmpresaRepository {

    private static final String SELECT_INSCRIPCIONES = """
            SELECT p.titulo AS publicacion, i.id_inscripcion,
                   concat_ws(' ', u.nombre, nullif(btrim(u.apellido), '')) AS nombre,
                   u.correo, i.creada_en, i.estado
            FROM public.publicaciones p
            LEFT JOIN public.inscripciones i ON i.id_publicacion = p.id_publicacion
            LEFT JOIN public.usuarios u ON u.id_usuario = i.id_usuario
            WHERE p.id_empresa = :idEmpresa
            """;

    private static final RowMapper<InscripcionReporte> INSCRIPCION = (rs, row) -> new InscripcionReporte(
            rs.getString("publicacion"),
            new InscritoEmpresaItem(rs.getLong("id_inscripcion"), rs.getString("nombre"), rs.getString("correo"),
                    rs.getObject("creada_en", OffsetDateTime.class), rs.getString("estado")));

    private final JdbcClient jdbc;

    InscritosEmpresaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<List<InscripcionReporte>> listarPorPublicacion(long idEmpresa, long idPublicacion) {
        return jdbc.sql(SELECT_INSCRIPCIONES + """
                AND p.id_publicacion = :idPublicacion
                ORDER BY i.creada_en DESC, i.id_inscripcion DESC
                """)
                .param("idPublicacion", idPublicacion)
                .param("idEmpresa", idEmpresa)
                .query(rs -> {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    // LEFT JOIN devuelve una fila sin inscripción si la publicación propia está vacía.
                    if (rs.getObject("id_inscripcion") == null) {
                        return Optional.of(List.of());
                    }

                    List<InscripcionReporte> resultado = new ArrayList<>();
                    int fila = 0;
                    do {
                        resultado.add(INSCRIPCION.mapRow(rs, fila++));
                    } while (rs.next());
                    return Optional.of(resultado);
                });
    }

    public List<InscripcionReporte> listarPorEmpresa(long idEmpresa) {
        return jdbc.sql(SELECT_INSCRIPCIONES + """
                AND i.id_inscripcion IS NOT NULL
                ORDER BY p.titulo, p.id_publicacion, i.creada_en DESC, i.id_inscripcion DESC
                """)
                .param("idEmpresa", idEmpresa)
                .query(INSCRIPCION)
                .list();
    }
}
