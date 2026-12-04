package com.denguard.auth.service;

import com.denguard.auth.domain.RegistrationAttempt;
import com.denguard.auth.domain.RegistrationPolicy;
import com.denguard.auth.dto.RegisterRequest;
import com.denguard.auth.dto.RegisterResponse;
import com.denguard.purposeterm.service.PurposeTermService;
import com.denguard.shared.error.ApiException;
import com.denguard.shared.error.ErrorCode;
import com.denguard.user.domain.Emails;
import com.denguard.user.domain.User;
import com.denguard.user.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cadastro público de cidadão (RF01): valida, normaliza, grava com hash BCrypt e registra o aceite do termo.
 */
@Service
public class RegistrationService {

    /** Restrição de unicidade do e-mail na tabela users (V1). */
    static final String EMAIL_UNIQUE_CONSTRAINT = "uk_users_email";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PurposeTermService purposeTermService;
    private final Clock clock;

    public RegistrationService(UserRepository userRepository, PasswordEncoder passwordEncoder,
            PurposeTermService purposeTermService, Clock clock) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.purposeTermService = purposeTermService;
        this.clock = clock;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {
        String termVersion = purposeTermService.currentVersion();
        RegistrationAttempt attempt = new RegistrationAttempt(request.name(), request.email(), request.password(),
                request.purposeTermAccepted(), request.termVersion());
        Map<String, String> violations = RegistrationPolicy.violations(attempt, termVersion);
        if (!violations.isEmpty()) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, violations);
        }

        String email = Emails.normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(ErrorCode.EMAIL_ALREADY_REGISTERED);
        }

        // O PostgreSQL guarda microssegundos; truncar mantém resposta e banco iguais
        Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        User user = User.newCitizen(UUID.randomUUID(), request.name().strip(), email,
                passwordEncoder.encode(request.password()), termVersion, now);
        try {
            return RegisterResponse.from(userRepository.saveAndFlush(user));
        } catch (DataIntegrityViolationException e) {
            // Corrida entre dois cadastros com o mesmo e-mail: a restrição do banco decide
            if (isEmailUniqueViolation(e)) {
                throw new ApiException(ErrorCode.EMAIL_ALREADY_REGISTERED);
            }
            throw e;
        }
    }

    private static boolean isEmailUniqueViolation(Throwable error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current instanceof ConstraintViolationException violation) {
                return EMAIL_UNIQUE_CONSTRAINT.equalsIgnoreCase(violation.getConstraintName());
            }
        }
        return false;
    }
}
