package com.denguard.user.domain;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Regras puras de e-mail: normalização e formato.
 */
public final class Emails {

    /** Tamanho máximo de um endereço (RFC 5321), igual à coluna users.email. */
    public static final int MAX_LENGTH = 254;

    private static final Pattern FORMAT = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private Emails() {
    }

    /**
     * Remove espaços nas pontas e converte para minúsculas; o restante é preservado.
     *
     * @return o e-mail normalizado, ou {@code null} se a entrada for nula
     */
    public static String normalize(String email) {
        return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }

    /** Indica se o texto tem formato de e-mail (parte local, arroba e domínio com ponto). */
    public static boolean hasValidFormat(String email) {
        return email != null && FORMAT.matcher(email).matches();
    }
}
