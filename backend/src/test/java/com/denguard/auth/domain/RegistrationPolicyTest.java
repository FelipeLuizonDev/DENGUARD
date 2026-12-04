package com.denguard.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Regras de campo do cadastro de cidadão (T1.01), sem Spring.
 */
class RegistrationPolicyTest {

    private static final String CURRENT_TERM = "2026-12-v1";

    private static RegistrationAttempt valid() {
        return new RegistrationAttempt("Ana Souza", "ana@exemplo.dev", "senha-forte-123", true, CURRENT_TERM);
    }

    private static RegistrationAttempt withPassword(String password) {
        return new RegistrationAttempt("Ana Souza", "ana@exemplo.dev", password, true, CURRENT_TERM);
    }

    @Test
    void validAttemptHasNoViolations() {
        assertThat(RegistrationPolicy.violations(valid(), CURRENT_TERM)).isEmpty();
    }

    @Test
    void scn_rf01_4_reportsEveryInvalidFieldTogether() {
        RegistrationAttempt attempt = new RegistrationAttempt("", "nao-e-email", "curta", true, CURRENT_TERM);

        assertThat(RegistrationPolicy.violations(attempt, CURRENT_TERM))
                .containsOnlyKeys("name", "email", "password");
    }

    @Test
    void scn_rf01_4_missingFieldsAreReported() {
        RegistrationAttempt attempt = new RegistrationAttempt(null, null, null, null, null);

        assertThat(RegistrationPolicy.violations(attempt, CURRENT_TERM))
                .containsOnlyKeys("name", "email", "password", "purposeTermAccepted", "termVersion");
    }

    @Test
    void scn_rf01_4_nameAndEmailLengthLimits() {
        RegistrationAttempt longName = new RegistrationAttempt("a".repeat(101), "ana@exemplo.dev",
                "senha-forte-123", true, CURRENT_TERM);
        RegistrationAttempt longEmail = new RegistrationAttempt("Ana", "a".repeat(250) + "@x.dev",
                "senha-forte-123", true, CURRENT_TERM);

        assertThat(RegistrationPolicy.violations(longName, CURRENT_TERM)).containsOnlyKeys("name");
        assertThat(RegistrationPolicy.violations(longEmail, CURRENT_TERM)).containsOnlyKeys("email");
    }

    @Test
    void scn_rf01_6_purposeTermMustBeAccepted() {
        RegistrationAttempt refused = new RegistrationAttempt("Ana", "ana@exemplo.dev", "senha-forte-123",
                false, CURRENT_TERM);

        assertThat(RegistrationPolicy.violations(refused, CURRENT_TERM)).containsOnlyKeys("purposeTermAccepted");
    }

    @Test
    void scn_rf01_7_termVersionMustBeCurrent() {
        RegistrationAttempt outdated = new RegistrationAttempt("Ana", "ana@exemplo.dev", "senha-forte-123",
                true, "2025-01-v0");

        assertThat(RegistrationPolicy.violations(outdated, CURRENT_TERM)).containsOnlyKeys("termVersion");
    }

    @Test
    void scn_rf01_10_passwordLimitCountsCharactersAndUtf8Bytes() {
        assertThat(RegistrationPolicy.violations(withPassword("a".repeat(7)), CURRENT_TERM))
                .containsOnlyKeys("password");
        assertThat(RegistrationPolicy.violations(withPassword("a".repeat(8)), CURRENT_TERM)).isEmpty();
        assertThat(RegistrationPolicy.violations(withPassword("a".repeat(72)), CURRENT_TERM)).isEmpty();
        assertThat(RegistrationPolicy.violations(withPassword("a".repeat(73)), CURRENT_TERM))
                .containsOnlyKeys("password");
        // 36 "á" = 72 bytes em UTF-8: aceita; 72 "á" = 144 bytes: rejeita mesmo com 72 caracteres
        assertThat(RegistrationPolicy.violations(withPassword("á".repeat(36)), CURRENT_TERM)).isEmpty();
        assertThat(RegistrationPolicy.violations(withPassword("á".repeat(72)), CURRENT_TERM))
                .containsOnlyKeys("password");
    }

    @Test
    void scn_rf01_11_passwordEqualToEmailIsRejected() {
        RegistrationAttempt attempt = new RegistrationAttempt("Ana", "ana@exemplo.dev", "ANA@Exemplo.dev",
                true, CURRENT_TERM);

        assertThat(RegistrationPolicy.violations(attempt, CURRENT_TERM)).containsOnlyKeys("password");
    }

    @Test
    void violationsAreMessageKeys() {
        RegistrationAttempt attempt = new RegistrationAttempt("", "x", "curta", false, "velha");

        assertThat(RegistrationPolicy.violations(attempt, CURRENT_TERM).values())
                .allMatch(value -> value.startsWith("validation."));
    }
}
