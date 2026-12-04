package com.denguard.user.repository;

import com.denguard.user.domain.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acesso à tabela users.
 */
public interface UserRepository extends JpaRepository<User, UUID> {

    /** @param email já normalizado */
    boolean existsByEmail(String email);

    /** @param email já normalizado */
    Optional<User> findByEmail(String email);
}
