package com.denguard.user.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Normalização de e-mail e criação de cidadão (T1.01), sem Spring.
 */
class UserDomainTest {

    @Test
    void scn_rf01_14_emailIsTrimmedAndLowercased() {
        assertThat(Emails.normalize("  Ana.Souza@Exemplo.DEV ")).isEqualTo("ana.souza@exemplo.dev");
        assertThat(Emails.normalize("ana+dengue@exemplo.dev")).isEqualTo("ana+dengue@exemplo.dev");
        assertThat(Emails.normalize(null)).isNull();
    }

    @Test
    void scn_rf01_14_newCitizenHidesPersonalDataInToString() {
        Instant now = Instant.parse("2026-12-04T13:00:00Z");
        User user = User.newCitizen(UUID.randomUUID(), "Ana Souza", "ana@exemplo.dev",
                "$2a$10$hashdeexemplo", "2026-12-v1", now);

        assertThat(user.getRole()).isEqualTo(Role.CITIZEN);
        assertThat(user.isActive()).isTrue();
        assertThat(user.getTokenVersion()).isZero();
        assertThat(user.getPurposeTermVersion()).isEqualTo("2026-12-v1");
        assertThat(user.getPurposeTermAcceptedAt()).isEqualTo(now);
        assertThat(user.getCreatedAt()).isEqualTo(now);
        assertThat(user.getUpdatedAt()).isEqualTo(now);
        assertThat(user.toString()).doesNotContain("ana@exemplo.dev", "$2a$10$hashdeexemplo", "Ana Souza");
    }
}
