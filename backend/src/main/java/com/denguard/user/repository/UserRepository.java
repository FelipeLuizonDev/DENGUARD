package com.denguard.user.repository;

import com.denguard.user.domain.User;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Acesso à tabela users.
 */
public interface UserRepository extends JpaRepository<User, UUID> {

    /** @param email já normalizado */
    boolean existsByEmail(String email);

    /** @param email já normalizado */
    Optional<User> findByEmail(String email);

    /**
     * Incrementa {@code token_version} de forma atômica no banco, invalidando todos os tokens já emitidos.
     *
     * @return número de linhas alteradas (1 se o usuário existe)
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE User u SET u.tokenVersion = u.tokenVersion + 1, u.updatedAt = :now WHERE u.id = :id")
    int incrementTokenVersion(@Param("id") UUID id, @Param("now") Instant now);
}
