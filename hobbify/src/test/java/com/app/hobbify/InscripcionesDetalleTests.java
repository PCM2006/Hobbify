package com.app.hobbify;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import jakarta.servlet.Filter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
class InscripcionesDetalleTests {
    @Autowired JdbcTemplate jdbc;
    @Autowired WebApplicationContext contexto;

    @Test void listadoPersonalEntregaTipoFechaUHorarioYEstadoSinExponerOtrasCuentas() throws Exception {
        long empresa = usuario("empresa-hu08@example.test");
        long persona = usuario("persona-hu08@example.test");
        usuario("otra-hu08@example.test");
        jdbc.update("INSERT INTO public.empresas(id_usuario, nombre_comercial) VALUES (?, 'Empresa HU08')", empresa);
        long lugar = publicacion(empresa, "lugar", "Lugar HU08");
        jdbc.update("INSERT INTO public.lugares(id_publicacion, ciudad, direccion, horario) VALUES (?, 'La Paz', 'Calle 1', 'Lunes a viernes de 09:00 a 18:00')", lugar);
        long taller = publicacion(empresa, "taller", "Taller HU08");
        jdbc.update("INSERT INTO public.talleres(id_publicacion, inicio_en, modalidad, ubicacion) VALUES (?, '2027-01-20T14:00:00Z', 'presencial', 'Sala HU08')", taller);
        for (long id : List.of(lugar, taller))
            jdbc.update("INSERT INTO public.inscripciones(id_usuario, id_publicacion, importe_acordado) VALUES (?, ?, 0)", persona, id);

        var mvc = MockMvcBuilders.webAppContextSetup(contexto)
                .addFilters(contexto.getBean("springSecurityFilterChain", Filter.class)).build();
        mvc.perform(get("/api/v1/inscripciones/mias")).andExpect(status().isUnauthorized());
        var response = mvc.perform(get("/api/v1/inscripciones/mias").session(sesion("persona-hu08@example.test")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.tipo == 'lugar')].horario").value("Lunes a viernes de 09:00 a 18:00"))
                .andExpect(jsonPath("$[?(@.tipo == 'lugar')].titulo").value("Lugar HU08"))
                .andExpect(jsonPath("$[?(@.tipo == 'taller')].inicioEn").isNotEmpty())
                .andExpect(jsonPath("$[?(@.tipo == 'taller')].estado").value("confirmada"))
                .andReturn().getResponse().getContentAsString();
        assertThat(response).contains("Lugar HU08", "Taller HU08");
        mvc.perform(get("/api/v1/inscripciones/mias").session(sesion("otra-hu08@example.test")))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
    }

    private long usuario(String correo) {
        return jdbc.queryForObject("INSERT INTO public.usuarios(nombre, correo, contrasena_hash) VALUES ('Prueba', ?, 'hash-prueba') RETURNING id_usuario", Long.class, correo);
    }
    private long publicacion(long empresa, String tipo, String titulo) {
        return jdbc.queryForObject("INSERT INTO public.publicaciones(id_empresa, tipo, titulo, descripcion, estado, inscripcion, publicada_en) VALUES (?, ?, ?, 'Descripción', 'publicada', 'abierta', now()) RETURNING id_publicacion", Long.class, empresa, tipo, titulo);
    }
    private MockHttpSession sesion(String correo) {
        var s = new MockHttpSession();
        s.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                new SecurityContextImpl(UsernamePasswordAuthenticationToken.authenticated(correo, null, List.of())));
        return s;
    }
}
