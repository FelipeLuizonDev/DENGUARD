package com.denguard.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

/**
 * O perfil neon não pode cair no banco local por falta de variável (T0.02).
 * Teste sem Spring e sem Docker: lê o arquivo do perfil.
 */
class NeonProfileTest {

    @Test
    void scn_rnf16_8_neonProfileRequiresDatabaseVariablesWithoutDefaults() throws IOException {
        PropertySource<?> neon = new YamlPropertySourceLoader()
                .load("neon", new ClassPathResource("application-neon.yml"))
                .getFirst();

        assertThat(neon.getProperty("spring.datasource.url")).isEqualTo("${DB_URL}");
        assertThat(neon.getProperty("spring.datasource.username")).isEqualTo("${DB_USER}");
        assertThat(neon.getProperty("spring.datasource.password")).isEqualTo("${DB_PASSWORD}");
    }
}
