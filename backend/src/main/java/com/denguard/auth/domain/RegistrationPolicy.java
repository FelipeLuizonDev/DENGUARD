package com.denguard.auth.domain;

import com.denguard.user.domain.Emails;
import com.denguard.user.domain.PasswordPolicy;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/**
 * Regras de campo do cadastro de cidadão. Devolve todas as violações juntas, como campo → chave de mensagem.
 */
public final class RegistrationPolicy {

    public static final int NAME_MAX_LENGTH = 100;

    private static final String REQUIRED = "validation.required";

    private RegistrationPolicy() {
    }

    /**
     * Valida o pedido. Nome e e-mail são considerados sem os espaços das pontas, e o e-mail em minúsculas.
     *
     * @param currentTermVersion versão vigente do termo de finalidade
     * @return violações por campo; vazio se o pedido for válido
     */
    public static Map<String, String> violations(RegistrationAttempt attempt, String currentTermVersion) {
        Map<String, String> violations = new TreeMap<>();

        String name = attempt.name() == null ? null : attempt.name().strip();
        if (name == null || name.isEmpty()) {
            violations.put("name", REQUIRED);
        } else if (name.codePointCount(0, name.length()) > NAME_MAX_LENGTH) {
            violations.put("name", "validation.name.size");
        }

        String email = Emails.normalize(attempt.email());
        if (email == null || email.isEmpty()) {
            violations.put("email", REQUIRED);
        } else if (email.length() > Emails.MAX_LENGTH) {
            violations.put("email", "validation.email.size");
        } else if (!Emails.hasValidFormat(email)) {
            violations.put("email", "validation.email.invalid");
        }

        PasswordPolicy.violation(attempt.password(), email)
                .ifPresent(key -> violations.put("password", key));

        if (attempt.purposeTermAccepted() == null) {
            violations.put("purposeTermAccepted", REQUIRED);
        } else if (!attempt.purposeTermAccepted()) {
            violations.put("purposeTermAccepted", "validation.purposeTerm.notAccepted");
        }

        if (attempt.termVersion() == null || attempt.termVersion().isBlank()) {
            violations.put("termVersion", REQUIRED);
        } else if (!attempt.termVersion().equals(currentTermVersion)) {
            violations.put("termVersion", "validation.termVersion.outdated");
        }

        return Collections.unmodifiableMap(violations);
    }
}
