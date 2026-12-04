package com.denguard.config;

import com.denguard.auth.domain.LoginAttemptLimiter;
import java.time.Clock;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Limite de falhas de login do ADR 0004: 5 por e-mail em 15 min, em memória (uma instância).
 */
@Configuration(proxyBeanMethods = false)
public class LoginLimitConfig {

    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);

    @Bean
    LoginAttemptLimiter loginAttemptLimiter(Clock clock) {
        return new LoginAttemptLimiter(MAX_FAILURES, WINDOW, clock);
    }
}
