package com.denguard.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.denguard.auth.dto.RegisterRequest;
import com.denguard.purposeterm.service.PurposeTermService;
import com.denguard.shared.error.ApiException;
import com.denguard.shared.error.ErrorCode;
import com.denguard.user.domain.User;
import com.denguard.user.repository.UserRepository;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Caso de uso do cadastro, com dependências simuladas (T1.01).
 */
class RegistrationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-04T13:00:00Z");

    private UserRepository userRepository;
    private RegistrationService service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(passwordEncoder.encode(any())).thenReturn("$2a$10$hash");
        PurposeTermService purposeTermService = mock(PurposeTermService.class);
        when(purposeTermService.currentVersion()).thenReturn("2026-12-v1");
        service = new RegistrationService(userRepository, passwordEncoder, purposeTermService,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static RegisterRequest request(String email) {
        return new RegisterRequest(" Ana Souza ", email, "senha-forte-123", true, "2026-12-v1");
    }

    @Test
    void scn_rf01_14_normalizesNameAndEmailBeforeSaving() {
        when(userRepository.existsByEmail("ana@exemplo.dev")).thenReturn(false);
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(call -> call.getArgument(0));

        var response = service.register(request(" ANA@Exemplo.dev "));

        assertThat(response.name()).isEqualTo("Ana Souza");
        assertThat(response.email()).isEqualTo("ana@exemplo.dev");
        assertThat(response.createdAt()).isEqualTo(NOW);
    }

    @Test
    void scn_rf01_4_invalidRequestIsRejectedBeforeTouchingRepository() {
        RegisterRequest invalid = new RegisterRequest("", "x", "curta", true, "2026-12-v1");

        assertThatThrownBy(() -> service.register(invalid))
                .isInstanceOfSatisfying(ApiException.class, ex -> {
                    assertThat(ex.code()).isEqualTo(ErrorCode.VALIDATION_FAILED);
                    assertThat(ex.fields()).containsOnlyKeys("name", "email", "password");
                });
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void scn_rf01_8_uniqueViolationInRaceBecomesConflict() {
        when(userRepository.existsByEmail("ana@exemplo.dev")).thenReturn(false);
        when(userRepository.saveAndFlush(any(User.class))).thenThrow(new DataIntegrityViolationException("dup",
                new ConstraintViolationException("dup", new SQLException("dup", "23505"), "uk_users_email")));

        assertThatThrownBy(() -> service.register(request("ana@exemplo.dev")))
                .isInstanceOfSatisfying(ApiException.class,
                        ex -> assertThat(ex.code()).isEqualTo(ErrorCode.EMAIL_ALREADY_REGISTERED));
    }

    @Test
    void otherIntegrityViolationsAreNotDisguisedAsConflict() {
        when(userRepository.existsByEmail("ana@exemplo.dev")).thenReturn(false);
        DataIntegrityViolationException other = new DataIntegrityViolationException("check",
                new ConstraintViolationException("check", new SQLException("check", "23514"), "users_role_check"));
        when(userRepository.saveAndFlush(any(User.class))).thenThrow(other);

        assertThatThrownBy(() -> service.register(request("ana@exemplo.dev"))).isSameAs(other);
    }
}
