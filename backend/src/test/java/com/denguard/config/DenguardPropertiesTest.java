package com.denguard.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

/**
 * A aplicação não sobe com configuração inválida e não expõe o segredo ao falhar (T0.02).
 */
class DenguardPropertiesTest {

    private static final String SHORT_SECRET = "segredo-curto-XYZ";

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesOnlyConfig.class)
            .withPropertyValues(
                    "denguard.jwt.issuer=denguard-api",
                    "denguard.jwt.audience=denguard-clients",
                    "denguard.jwt.ttl=30m",
                    "denguard.storage.dir=./uploads",
                    "denguard.cors.allowed-origins=http://localhost:4200",
                    "denguard.purpose-term.version=2026-12-v1");

    @Test
    void validConfigurationIsBound() {
        runner.withPropertyValues("denguard.jwt.secret=" + "s".repeat(32)).run(context -> {
            assertThat(context).hasNotFailed();
            DenguardProperties properties = context.getBean(DenguardProperties.class);
            assertThat(properties.jwt().ttl()).isEqualTo(Duration.ofMinutes(30));
            assertThat(properties.cors().allowedOrigins()).containsExactly("http://localhost:4200");
            assertThat(properties.jwt().toString()).doesNotContain("s".repeat(32));
        });
    }

    @Test
    void scn_rnf16_7_missingOrShortJwtSecretPreventsStartupWithoutLeakingIt() {
        runner.run(context -> {
            assertThat(context).hasFailed();
            assertThat(failureMessages(context.getStartupFailure())).contains("denguard.jwt.secret");
        });

        runner.withPropertyValues("denguard.jwt.secret=" + SHORT_SECRET).run(context -> {
            assertThat(context).hasFailed();
            String messages = failureMessages(context.getStartupFailure());
            assertThat(messages).contains("denguard.jwt.secret").doesNotContain(SHORT_SECRET);
        });
    }

    @Test
    void scn_rnf16_9_wildcardCorsOriginIsRejected() {
        runner.withPropertyValues(
                        "denguard.jwt.secret=" + "s".repeat(32),
                        "denguard.cors.allowed-origins=*")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void scn_rf01_9_purposeTermVersionMustBeShortSafeAndPresent() {
        String secret = "denguard.jwt.secret=" + "s".repeat(32);

        runner.withPropertyValues(secret).run(context ->
                assertThat(context.getBean(DenguardProperties.class).purposeTerm().version())
                        .isEqualTo("2026-12-v1"));
        runner.withPropertyValues(secret, "denguard.purpose-term.version=")
                .run(context -> assertThat(context).hasFailed());
        runner.withPropertyValues(secret, "denguard.purpose-term.version=" + "v".repeat(31))
                .run(context -> assertThat(context).hasFailed());
        runner.withPropertyValues(secret, "denguard.purpose-term.version=../segredo")
                .run(context -> assertThat(context).hasFailed());
    }

    /** Junta as mensagens de toda a cadeia de causas da falha de subida. */
    private static String failureMessages(Throwable failure) {
        List<String> messages = new ArrayList<>();
        for (Throwable current = failure; current != null; current = current.getCause()) {
            messages.add(String.valueOf(current.getMessage()));
        }
        return String.join("\n", messages);
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(DenguardProperties.class)
    static class PropertiesOnlyConfig {
    }
}
