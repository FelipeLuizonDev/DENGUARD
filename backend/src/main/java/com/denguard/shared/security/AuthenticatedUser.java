package com.denguard.shared.security;

import com.denguard.user.domain.Role;
import java.util.UUID;

/**
 * Usuário da requisição autenticada, com o papel lido do banco (ADR 0004). É o que as rotas recebem,
 * nunca a entidade.
 */
public record AuthenticatedUser(UUID id, Role role) {
}
