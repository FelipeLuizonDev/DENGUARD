package com.denguard.user.domain;

/**
 * Papel de uma conta. O cadastro público cria sempre {@link #CITIZEN}.
 */
public enum Role {
    CITIZEN,
    AGENT,
    ADMIN
}
