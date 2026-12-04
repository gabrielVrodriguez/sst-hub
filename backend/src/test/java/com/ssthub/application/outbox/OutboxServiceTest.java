package com.ssthub.application.outbox;

import com.ssthub.application.common.NotFoundException;
import com.ssthub.application.common.StateConflictException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-03T15:00:00Z");

    @Mock
    private OutboxDispatchStore store;
    @Mock
    private TargetSimulation target;

    private OutboxService service;

    @BeforeEach
    void setUp() {
        service = new OutboxService(store, target, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static OutboxEventView event(OutboxEventStatus status, int attempts) {
        return new OutboxEventView("e-1", "ASO_ISSUED", "ASO", 7L, status, attempts, "Destino indisponível (simulado).",
                NOW, NOW, null);
    }

    @Test
    @DisplayName("a FAILED event is requeued and returned as PENDING")
    void retryFailed() {
        when(store.find("e-1")).thenReturn(Optional.of(event(OutboxEventStatus.FAILED, 5)), Optional.of(event(OutboxEventStatus.PENDING, 0)));
        when(store.requeueFailed("e-1", NOW)).thenReturn(true);

        assertEquals(OutboxEventStatus.PENDING, service.retry("e-1").getStatus());
    }

    @Test
    @DisplayName("events that are not FAILED cannot be retried")
    void retryRejected() {
        when(store.find("e-1")).thenReturn(Optional.of(event(OutboxEventStatus.PROCESSED, 1)));

        StateConflictException error = assertThrows(StateConflictException.class, () -> service.retry("e-1"));

        assertEquals("Só é possível reprocessar eventos com status \"Falhou\".", error.getMessage());
        verify(store, never()).requeueFailed(anyString(), any());
    }

    @Test
    @DisplayName("a concurrent change between reading and requeueing is also a conflict")
    void retryRace() {
        when(store.find("e-1")).thenReturn(Optional.of(event(OutboxEventStatus.FAILED, 5)));
        when(store.requeueFailed("e-1", NOW)).thenReturn(false);

        assertThrows(StateConflictException.class, () -> service.retry("e-1"));
    }

    @Test
    @DisplayName("an unknown event is not found")
    void unknown() {
        when(store.find("nope")).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.retry("nope"));
    }

    @Test
    @DisplayName("the summary lists every status, zero included")
    void summary() {
        when(store.countByStatus()).thenReturn(Collections.singletonMap(OutboxEventStatus.PROCESSED, 3L));

        Map<OutboxEventStatus, Long> summary = service.summary();

        assertEquals(4, summary.size());
        assertEquals(3L, summary.get(OutboxEventStatus.PROCESSED));
        assertEquals(0L, summary.get(OutboxEventStatus.FAILED));
    }

    @Test
    @DisplayName("changing the target mode returns the new status")
    void targetMode() {
        when(target.status()).thenReturn(new TargetStatus(TargetMode.UNAVAILABLE, 2, 0));

        assertEquals(TargetMode.UNAVAILABLE, service.changeTargetMode(TargetMode.UNAVAILABLE).getMode());
        verify(target).changeMode(TargetMode.UNAVAILABLE);
    }
}
