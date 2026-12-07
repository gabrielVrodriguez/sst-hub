package com.ssthub.application.outbox;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RetryPolicyTest {

    private static final Instant NOW = Instant.parse("2026-12-03T15:00:00Z");

    @Test
    @DisplayName("backoff doubles from 2 s after each failed attempt: 2, 4, 8, 16 s")
    void exponentialBackoff() {
        assertEquals(Optional.of(NOW.plusSeconds(2)), RetryPolicy.nextAttempt(1, NOW));
        assertEquals(Optional.of(NOW.plusSeconds(4)), RetryPolicy.nextAttempt(2, NOW));
        assertEquals(Optional.of(NOW.plusSeconds(8)), RetryPolicy.nextAttempt(3, NOW));
        assertEquals(Optional.of(NOW.plusSeconds(16)), RetryPolicy.nextAttempt(4, NOW));
    }

    @Test
    @DisplayName("the 5th failure exhausts the retries")
    void boundedAttempts() {
        assertEquals(5, RetryPolicy.MAX_ATTEMPTS);
        assertFalse(RetryPolicy.nextAttempt(5, NOW).isPresent());
        assertFalse(RetryPolicy.nextAttempt(6, NOW).isPresent());
    }

    @Test
    @DisplayName("delays are capped at 5 minutes and attempts start at 1")
    void capAndValidation() {
        assertEquals(Duration.ofMinutes(5), RetryPolicy.delayAfter(30));
        assertThrows(IllegalArgumentException.class, () -> RetryPolicy.nextAttempt(0, NOW));
    }
}
