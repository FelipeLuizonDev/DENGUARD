package com.denguard.user.domain;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Política de senha. O limite de 72 bytes existe porque o BCrypt só considera os primeiros 72 bytes.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 72;
    public static final int MAX_BYTES = 72;

    private PasswordPolicy() {
    }

    /**
     * Valida a senha de uma conta.
     *
     * @param password senha em texto puro (nunca registrada em log)
     * @param email e-mail da conta, para impedir senha igual a ele
     * @return a chave de mensagem da violação, se houver
     */
    public static Optional<String> violation(String password, String email) {
        if (password == null || password.isEmpty()) {
            return Optional.of("validation.required");
        }
        int length = password.codePointCount(0, password.length());
        if (length < MIN_LENGTH || length > MAX_LENGTH
                || password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            return Optional.of("validation.password.size");
        }
        if (email != null && password.strip().equalsIgnoreCase(email.strip())) {
            return Optional.of("validation.password.equalsEmail");
        }
        return Optional.empty();
    }
}
