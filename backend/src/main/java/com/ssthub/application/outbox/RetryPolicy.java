package com.ssthub.application.outbox;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Bounded retries with exponential backoff (ADR-009): after failed attempt {@code n} the next
 * attempt is due {@code 2 s × 2^(n−1)} later (capped at 5 minutes); after the 5th failure there is
 * no next attempt and the event becomes {@code FAILED}.
 */
public final class RetryPolicy {

    public static final int MAX_ATTEMPTS = 5;
    static final Duration BASE_DELAY = Duration.ofSeconds(2);
    static final Duration MAX_DELAY = Duration.ofMinutes(5);

    private RetryPolicy() {
    }

    /** When to try again after {@code failedAttempt} (1-based) failed at {@code now}; empty when retries are exhausted. */
    public static Optional<Instant> nextAttempt(int failedAttempt, Instant now) {
        if (failedAttempt < 1) {
            throw new IllegalArgumentException("Attempts start at 1");
        }
        if (failedAttempt >= MAX_ATTEMPTS) {
            return Optional.empty();
        }
        return Optional.of(now.plus(delayAfter(failedAttempt)));
    }

    static Duration delayAfter(int failedAttempt) {
        long factor = 1L << Math.min(failedAttempt - 1, 20);
        Duration delay = BASE_DELAY.multipliedBy(factor);
        return delay.compareTo(MAX_DELAY) > 0 ? MAX_DELAY : delay;
    }
}
