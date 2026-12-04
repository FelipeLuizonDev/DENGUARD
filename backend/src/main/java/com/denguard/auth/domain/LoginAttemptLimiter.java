package com.denguard.auth.domain;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Limite de falhas de login por chave (o e-mail normalizado), em janela deslizante e em memória (ADR 0004).
 * Com {@code maxFailures} falhas dentro da janela, a chave fica bloqueada até a mais antiga sair dela.
 * Cada chave guarda no máximo {@code maxFailures} instantes, e chaves vencidas são descartadas.
 */
public final class LoginAttemptLimiter {

    /** Acima deste número de chaves, cada falha registrada também limpa as vencidas. */
    static final int PURGE_THRESHOLD = 1024;

    private final int maxFailures;
    private final Duration window;
    private final Clock clock;
    private final ConcurrentMap<String, Deque<Instant>> failures = new ConcurrentHashMap<>();

    public LoginAttemptLimiter(int maxFailures, Duration window, Clock clock) {
        if (maxFailures < 1 || window.isNegative() || window.isZero()) {
            throw new IllegalArgumentException("Limite e janela devem ser positivos");
        }
        this.maxFailures = maxFailures;
        this.window = window;
        this.clock = clock;
    }

    /**
     * @return quanto falta para a chave voltar a tentar, ou vazio se ela não estiver bloqueada
     */
    public Optional<Duration> blockedFor(String key) {
        Instant now = clock.instant();
        Duration[] remaining = new Duration[1];
        // Tudo dentro do compute, que é atômico por chave
        failures.computeIfPresent(key, (k, times) -> {
            Deque<Instant> recent = dropExpired(times, now);
            if (recent != null && recent.size() >= maxFailures) {
                remaining[0] = Duration.between(now, recent.peekFirst().plus(window));
            }
            return recent;
        });
        return Optional.ofNullable(remaining[0]);
    }

    /** Registra uma falha de login para a chave. */
    public void recordFailure(String key) {
        Instant now = clock.instant();
        failures.compute(key, (k, times) -> {
            Deque<Instant> recent = times == null ? null : dropExpired(times, now);
            if (recent == null) {
                recent = new ArrayDeque<>();
            }
            recent.addLast(now);
            while (recent.size() > maxFailures) {
                recent.removeFirst();
            }
            return recent;
        });
        if (failures.size() > PURGE_THRESHOLD) {
            purgeExpired();
        }
    }

    /** Esquece as falhas da chave (login bem-sucedido). */
    public void reset(String key) {
        failures.remove(key);
    }

    /** Remove as chaves cujas falhas já saíram todas da janela. */
    public void purgeExpired() {
        Instant now = clock.instant();
        failures.keySet().forEach(key -> failures.computeIfPresent(key, (k, times) -> dropExpired(times, now)));
    }

    /** Número de chaves com falhas guardadas (para testes e monitoramento). */
    public int trackedKeys() {
        return failures.size();
    }

    /**
     * Tira as falhas fora da janela; devolve {@code null} (remove a chave) se não sobrar nenhuma.
     * Só é chamado dentro de {@code compute}, que garante acesso exclusivo à fila da chave.
     */
    private Deque<Instant> dropExpired(Deque<Instant> times, Instant now) {
        Instant windowStart = now.minus(window);
        while (!times.isEmpty() && !times.peekFirst().isAfter(windowStart)) {
            times.removeFirst();
        }
        return times.isEmpty() ? null : times;
    }
}
