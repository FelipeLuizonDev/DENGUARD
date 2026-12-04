package com.denguard.auth.dto;

/**
 * Corpo de {@code POST /api/auth/login}. O {@link #toString()} não expõe e-mail nem senha.
 */
public record LoginRequest(String email, String password) {

    @Override
    public String toString() {
        return "LoginRequest[***]";
    }
}
