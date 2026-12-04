package com.denguard.auth.dto;

/**
 * Corpo de {@code POST /api/auth/register}. As regras de campo ficam em
 * {@link com.denguard.auth.domain.RegistrationPolicy}; campos extras (como {@code role}) são ignorados.
 * O {@link #toString()} não expõe nome, e-mail nem senha.
 */
public record RegisterRequest(
        String name,
        String email,
        String password,
        Boolean purposeTermAccepted,
        String termVersion) {

    @Override
    public String toString() {
        return "RegisterRequest[termVersion=" + termVersion + "]";
    }
}
