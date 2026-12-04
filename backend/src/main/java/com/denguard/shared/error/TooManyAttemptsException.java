package com.denguard.shared.error;

import java.time.Duration;

/**
 * Limite de tentativas atingido: vira 429 {@code TOO_MANY_ATTEMPTS} com o cabeçalho {@code Retry-After}.
 */
public class TooManyAttemptsException extends ApiException {

    private final Duration retryAfter;

    public TooManyAttemptsException(Duration retryAfter) {
        super(ErrorCode.TOO_MANY_ATTEMPTS);
        this.retryAfter = retryAfter;
    }

    /** Segundos até poder tentar de novo, arredondados para cima (mínimo 1). */
    public long retryAfterSeconds() {
        long seconds = retryAfter.toSeconds() + (retryAfter.toNanosPart() > 0 ? 1 : 0);
        return Math.max(1, seconds);
    }
}
