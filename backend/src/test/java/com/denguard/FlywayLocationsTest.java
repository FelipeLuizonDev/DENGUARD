package com.denguard;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * Garante que dado de desenvolvimento nunca chega a ambientes reais (regra R8 da T0.01).
 * Teste sem Spring e sem Docker: lê os arquivos de configuração e de migration.
 */
class FlywayLocationsTest {

    @Test
    void scn_rnf15_5_neonProfileExcludesDevSeed() throws IOException {
        assertThat(flywayLocations("application-neon.yml")).isEqualTo("classpath:db/migration");

        Resource[] schemaMigrations = new PathMatchingResourcePatternResolver()
                .getResources("classpath:db/migration/*.sql");
        assertThat(Arrays.stream(schemaMigrations).map(Resource::getFilename))
                .isNotEmpty()
                .noneMatch(name -> name.contains("dev"));
        assertThat(new ClassPathResource("db/dev/V2__dev_seed_region.sql").exists()).isTrue();
    }

    private static Object flywayLocations(String file) throws IOException {
        PropertySource<?> source = new YamlPropertySourceLoader()
                .load(file, new ClassPathResource(file))
                .getFirst();
        return source.getProperty("spring.flyway.locations");
    }
}
