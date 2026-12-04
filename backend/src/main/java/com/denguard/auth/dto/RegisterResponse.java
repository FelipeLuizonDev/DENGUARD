package com.denguard.auth.dto;

import com.denguard.user.domain.Role;
import com.denguard.user.domain.User;
import java.time.Instant;
import java.util.UUID;

/**
 * Conta criada, devolvida ao próprio cidadão. Nunca inclui senha nem hash.
 */
public record RegisterResponse(UUID id, String name, String email, Role role, Instant createdAt) {

    public static RegisterResponse from(User user) {
        return new RegisterResponse(user.getId(), user.getName(), user.getEmail(), user.getRole(),
                user.getCreatedAt());
    }

    @Override
    public String toString() {
        return "RegisterResponse[id=" + id + ", role=" + role + "]";
    }
}
