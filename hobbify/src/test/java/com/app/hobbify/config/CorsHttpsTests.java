package com.app.hobbify.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

class CorsHttpsTests {
    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withPropertyValues("spring.profiles.active=proxy",
                    "HOBBIFY_FRONTEND_ORIGINS=http://localhost:5173")
            .withUserConfiguration(ConfiguracionCors.class);

    @ParameterizedTest
    @ValueSource(strings = {"https://localhost:5173", "https://localhost:8443", "http://localhost:5173"})
    void permiteLoginLocalAunqueEnvConserveElOrigenHttp(String origin) {
        context.run(app -> {
            var request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
            request.addHeader("Origin", origin);
            var response = new MockHttpServletResponse();
            var reachedLogin = new AtomicBoolean();
            new CorsFilter(app.getBean(UrlBasedCorsConfigurationSource.class))
                    .doFilter(request, response, (req, res) -> reachedLogin.set(true));
            assertThat(reachedLogin).isTrue();
            assertThat(response.getHeader("Access-Control-Allow-Origin")).isEqualTo(origin);
            assertThat(response.getHeader("Access-Control-Allow-Credentials")).isEqualTo("true");
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://ajeno.example", "https://localhost:9999"})
    void sigueRechazandoOrigenesNoAutorizados(String origin) {
        context.run(app -> {
            var request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
            request.addHeader("Origin", origin);
            var response = new MockHttpServletResponse();
            var reachedLogin = new AtomicBoolean();
            new CorsFilter(app.getBean(UrlBasedCorsConfigurationSource.class))
                    .doFilter(request, response, (req, res) -> reachedLogin.set(true));
            assertThat(reachedLogin).isFalse();
            assertThat(response.getStatus()).isEqualTo(403);
            assertThat(response.getContentAsString()).isEqualTo("Invalid CORS request");
        });
    }

    @Configuration(proxyBeanMethods = false)
    static class ConfiguracionCors {
        @Bean
        UrlBasedCorsConfigurationSource cors(@Value("${hobbify.frontend.origenes}") List<String> origins) {
            return new SeguridadConfig().cors(origins);
        }
    }
}
