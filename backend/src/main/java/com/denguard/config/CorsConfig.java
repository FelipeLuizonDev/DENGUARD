package com.denguard.config;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * CORS da API: só as origens de {@code denguard.cors.allowed-origins}, sem cookies.
 */
@Configuration
public class CorsConfig {

    /** Cabeçalho de correlação que o navegador pode ler (ver RequestIdFilter). */
    public static final String REQUEST_ID_HEADER = "X-Request-Id";

    @Bean
    CorsConfigurationSource corsConfigurationSource(DenguardProperties properties) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(properties.cors().allowedOrigins());
        cors.setAllowedMethods(List.of("GET", "POST", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE, REQUEST_ID_HEADER));
        cors.setExposedHeaders(List.of(REQUEST_ID_HEADER));
        cors.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", cors);
        return source;
    }
}
