package com.app.hobbify;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Transactional
class VisitasAcceptanceTests {
    @Autowired WebApplicationContext context;
    @Autowired JdbcTemplate jdbc;
    @Autowired com.app.hobbify.service.CuentaService cuentas;
    MockMvc mvc;
    long id;

    @BeforeEach void datos() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class)).build();
        long empresa = cuenta("empresa-visitas@example.test");
        cuenta("persona-visitas@example.test");
        jdbc.update("INSERT INTO public.empresas(id_usuario, nombre_comercial) VALUES (?, 'Visitas')", empresa);
        id = jdbc.queryForObject("INSERT INTO public.publicaciones(id_empresa,tipo,titulo,descripcion,estado,inscripcion,publicada_en) VALUES (?,'lugar','Visitas','Descripción','publicada','abierta',now()) RETURNING id_publicacion", Long.class, empresa);
        jdbc.update("INSERT INTO public.lugares(id_publicacion, ciudad,direccion) VALUES (?,'La Paz','Calle 1')", id);
    }

    @Test void cuentaUnaVezPorCuentaAunqueCambieLaSesion() throws Exception {
        for (int i=0;i<3;i++) mvc.perform(get("/api/v1/publicaciones/{id}",id)
                .session(sesion("persona-visitas@example.test"))).andExpect(status().isOk());
        assertThat(total()).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM public.visitas_publicacion WHERE sesion_hash IS NOT NULL", Long.class)).isZero();
    }

    @Test void cuentaUnaVezPorSesionAnonimaYNoGuardaElIdEnClaro() throws Exception {
        var anonima = new MockHttpSession();
        for (int i=0;i<3;i++) mvc.perform(get("/api/v1/publicaciones/{id}",id).session(anonima)).andExpect(status().isOk());
        assertThat(total()).isEqualTo(1);
        String hash = jdbc.queryForObject("SELECT sesion_hash FROM public.visitas_publicacion WHERE id_publicacion=?",String.class,id);
        assertThat(hash).hasSize(64).isNotEqualTo(anonima.getId());
        mvc.perform(get("/api/v1/publicaciones/{id}",id).session(new MockHttpSession())).andExpect(status().isOk());
        assertThat(total()).isEqualTo(2);
    }

    @Test void listadoYFichaPrivadaNoCuentanVisitasYElContadorEmpiezaEnCero() throws Exception {
        String initial = mvc.perform(get("/api/v1/publicaciones/mias").session(sesion("empresa-visitas@example.test")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(initial).contains("\"visitas\":0");
        mvc.perform(get("/api/v1/publicaciones/mias/{id}",id).session(sesion("empresa-visitas@example.test"))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/publicaciones")).andExpect(status().isOk());
        assertThat(total()).isZero();
        mvc.perform(get("/api/v1/publicaciones/{id}",id)).andExpect(status().isOk());
        String result = mvc.perform(get("/api/v1/publicaciones/mias").session(sesion("empresa-visitas@example.test")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(result).contains("\"visitas\":1");
    }

    @Test void borradoresEInexistentesNoGeneranVisitas() throws Exception {
        jdbc.update("UPDATE public.publicaciones SET estado='borrador' WHERE id_publicacion=?",id);
        mvc.perform(get("/api/v1/publicaciones/{id}",id)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/publicaciones/{id}",Long.MAX_VALUE)).andExpect(status().isNotFound());
        assertThat(total()).isZero();
    }

    long total() { return jdbc.queryForObject("SELECT count(*) FROM public.visitas_publicacion WHERE id_publicacion=?",Long.class,id); }
    long cuenta(String correo) { return jdbc.queryForObject("INSERT INTO public.usuarios(nombre,correo,contrasena_hash) VALUES ('Visitas',?,'hash-prueba') RETURNING id_usuario",Long.class,correo); }
    MockHttpSession sesion(String correo) {
        var session = new MockHttpSession();
        var principal = cuentas.loadUserByUsername(correo);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
            new SecurityContextImpl(UsernamePasswordAuthenticationToken.authenticated(principal,null,principal.getAuthorities())));
        return session;
    }
}
