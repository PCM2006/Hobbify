package com.app.hobbify.repository;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class VisitaRepository {
    private final JdbcClient jdbc;

    VisitaRepository(JdbcClient jdbc) { this.jdbc = jdbc; }

    public void registrar(long publicacion, Long usuario, String sesionHash) {
        jdbc.sql("""
                INSERT INTO public.visitas_publicacion(id_publicacion, id_usuario, sesion_hash)
                VALUES (:publicacion, :usuario, :sesion)
                ON CONFLICT DO NOTHING
                """)
                .param("publicacion", publicacion)
                .param("usuario", usuario, java.sql.Types.BIGINT)
                .param("sesion", sesionHash, java.sql.Types.CHAR).update();
    }
}
