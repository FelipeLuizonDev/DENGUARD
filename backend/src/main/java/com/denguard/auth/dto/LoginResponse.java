package com.denguard.auth.dto;

import com.denguard.user.domain.Role;
import java.time.Instant;

/**
 * Token emitido no login. O {@code role} serve para o cliente escolher a tela inicial; a autorização no
 * servidor sempre usa o papel do banco. O {@link #toString()} não mostra o token.
 */
public record LoginResponse(String token, String type, Instant expiresAt, Role role) {

    public static final String BEARER = "Bearer";

    @Override
    public String toString() {
        return "LoginResponse[token=***, type=" + type + ", expiresAt=" + expiresAt + ", role=" + role + "]";
    }
}
