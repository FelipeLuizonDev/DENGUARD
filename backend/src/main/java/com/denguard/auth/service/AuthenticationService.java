package com.denguard.auth.service;

import com.denguard.auth.domain.LoginAttemptLimiter;
import com.denguard.auth.dto.LoginRequest;
import com.denguard.auth.dto.LoginResponse;
import com.denguard.shared.error.ApiException;
import com.denguard.shared.error.ErrorCode;
import com.denguard.shared.error.TooManyAttemptsException;
import com.denguard.shared.security.AuthenticatedUser;
import com.denguard.user.domain.Emails;
import com.denguard.user.domain.PasswordPolicy;
import com.denguard.user.domain.User;
import com.denguard.user.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Login (RF02): confere credenciais com limite de falhas por e-mail e emite o JWT (ADR 0004).
 */
@Service
public class AuthenticationService {

    private static final String REQUIRED = "validation.required";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptLimiter limiter;
    private final TokenService tokenService;
    private final Clock clock;

    /** Hash de uma senha aleatória: com e-mail inexistente, a conferência leva o mesmo tempo (R2). */
    private final String unknownUserHash;

    public AuthenticationService(UserRepository userRepository, PasswordEncoder passwordEncoder,
            LoginAttemptLimiter limiter, TokenService tokenService, Clock clock) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.limiter = limiter;
        this.tokenService = tokenService;
        this.clock = clock;
        this.unknownUserHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Map<String, String> violations = new TreeMap<>();
        if (request.email() == null || request.email().isBlank()) {
            violations.put("email", REQUIRED);
        }
        if (request.password() == null || request.password().isEmpty()) {
            violations.put("password", REQUIRED);
        }
        if (!violations.isEmpty()) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, violations);
        }

        String email = Emails.normalize(request.email());
        limiter.blockedFor(email).ifPresent(remaining -> {
            throw new TooManyAttemptsException(remaining);
        });

        Optional<User> user = userRepository.findByEmail(email);
        boolean passwordMatches = passwordMatches(request.password(),
                user.map(User::getPasswordHash).orElse(unknownUserHash));
        if (user.isEmpty() || !user.get().isActive() || !passwordMatches) {
            limiter.recordFailure(email);
            throw new ApiException(ErrorCode.INVALID_CREDENTIALS);
        }

        limiter.reset(email);
        TokenService.IssuedToken token = tokenService.issue(user.get());
        return new LoginResponse(token.value(), LoginResponse.BEARER, token.expiresAt(), user.get().getRole());
    }

    /**
     * Logout: incrementa {@code token_version}, o que invalida todos os tokens já emitidos para o usuário,
     * inclusive em outros aparelhos (ADR 0004).
     */
    @Transactional
    public void logout(AuthenticatedUser user) {
        // O PostgreSQL guarda microssegundos
        userRepository.incrementTokenVersion(user.id(), clock.instant().truncatedTo(ChronoUnit.MICROS));
    }

    /** Senha acima do limite do BCrypt nunca confere (R3) e não chega ao codificador. */
    private boolean passwordMatches(String password, String hash) {
        if (password.getBytes(StandardCharsets.UTF_8).length > PasswordPolicy.MAX_BYTES) {
            return false;
        }
        return passwordEncoder.matches(password, hash);
    }
}
