package com.ssthub.adapters.inbound.rest.outbox;

import com.ssthub.application.outbox.OutboxEventStatus;
import com.ssthub.application.outbox.OutboxEventView;
import com.ssthub.application.outbox.TargetMode;
import com.ssthub.application.outbox.TargetStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OutboxResponsesTest {

    private static final Instant NOW = Instant.parse("2026-12-03T15:00:00Z");

    @Test
    @DisplayName("events expose identity, aggregate and delivery state")
    void event() {
        OutboxEventResponse response = OutboxEventResponse.from(new OutboxEventView("e-1", "ASO_ISSUED", "ASO", 7L,
                OutboxEventStatus.PENDING, 2, "Destino indisponível (simulado).", NOW, NOW.plusSeconds(4), null));

        assertEquals("e-1", response.getEventId());
        assertEquals("ASO", response.getAggregateType());
        assertEquals(7L, response.getAggregateId());
        assertEquals("PENDING", response.getStatus());
        assertEquals(2, response.getAttempts());
        assertEquals(NOW.plusSeconds(4), response.getNextAttemptAt());
        assertEquals("Destino indisponível (simulado).", response.getLastError());
    }

    @Test
    @DisplayName("the target exposes its mode and counters")
    void target() {
        TargetResponse response = TargetResponse.from(new TargetStatus(TargetMode.ACK_LOST, 4, 1));

        assertEquals("ACK_LOST", response.getMode());
        assertEquals(4, response.getReceived());
        assertEquals(1, response.getDuplicatesIgnored());
    }
}
