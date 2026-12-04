package com.denguard.auth.domain;

/**
 * Dados enviados num pedido de cadastro, ainda não validados. O {@link #toString()} oculta os dados pessoais.
 */
public record RegistrationAttempt(
        String name,
        String email,
        String password,
        Boolean purposeTermAccepted,
        String termVersion) {

    @Override
    public String toString() {
        return "RegistrationAttempt[termVersion=" + termVersion + "]";
    }
}
