package com.ssthub.application.outbox;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxDispatcherTest {

    private static final Instant NOW = Instant.parse("2026-12-03T15:00:00Z");

    @Mock
    private OutboxDispatchStore store;
    @Mock
    private IntegrationEventPublisher publisher;

    private OutboxDispatcher dispatcher;

    @BeforeEach
    void setUp() {
        dispatcher = new OutboxDispatcher(store, publisher, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static OutboxMessage message(String id, int attempt) {
        return new OutboxMessage(id, "ASO_ISSUED", "ASO", 7L, "{\"asoId\":7}", attempt);
    }

    private void claims(OutboxMessage... messages) {
        when(store.claim(OutboxDispatcher.BATCH_SIZE, NOW, OutboxDispatcher.LEASE)).thenReturn(Arrays.asList(messages));
    }

    @Test
    @DisplayName("a delivered event is marked processed with its attempt as fencing token")
    void delivered() {
        claims(message("e-1", 1));
        when(store.markProcessed("e-1", 1, NOW)).thenReturn(true);

        assertEquals(1, dispatcher.dispatchDue());

        verify(publisher).publish(any());
        verify(store).markProcessed("e-1", 1, NOW);
        verify(store, never()).scheduleRetry(anyString(), anyInt(), any(), any());
    }

    @Test
    @DisplayName("a failed delivery before the last attempt is retried with backoff and the error summary")
    void retried() {
        claims(message("e-1", 2));
        doThrow(new EventDeliveryException("Destino indisponível (simulado).")).when(publisher).publish(any());
        when(store.scheduleRetry("e-1", 2, NOW.plusSeconds(4), "Destino indisponível (simulado).")).thenReturn(true);

        dispatcher.dispatchDue();

        verify(store).scheduleRetry("e-1", 2, NOW.plusSeconds(4), "Destino indisponível (simulado).");
        verify(store, never()).markProcessed(anyString(), anyInt(), any());
        verify(store, never()).markFailed(anyString(), anyInt(), any());
    }

    @Test
    @DisplayName("the 5th failure marks the event FAILED")
    void exhausted() {
        claims(message("e-1", 5));
        doThrow(new EventDeliveryException("Destino indisponível (simulado).")).when(publisher).publish(any());
        when(store.markFailed("e-1", 5, "Destino indisponível (simulado).")).thenReturn(true);

        dispatcher.dispatchDue();

        verify(store).markFailed("e-1", 5, "Destino indisponível (simulado).");
        verify(store, never()).scheduleRetry(anyString(), anyInt(), any(), any());
    }

    @Test
    @DisplayName("an unexpected runtime exception counts as a failed attempt, summarized by its type only")
    void unexpectedFailure() {
        claims(message("e-1", 1));
        doThrow(new IllegalStateException("connection to 10.0.0.5 refused, payload {...}")).when(publisher).publish(any());
        when(store.scheduleRetry(eq("e-1"), eq(1), eq(NOW.plusSeconds(2)), anyString())).thenReturn(true);

        dispatcher.dispatchDue();

        verify(store).scheduleRetry("e-1", 1, NOW.plusSeconds(2), "Erro inesperado na entrega: IllegalStateException");
    }

    @Test
    @DisplayName("one failing event does not stop the others in the batch")
    void batchContinues() {
        claims(message("e-1", 1), message("e-2", 1));
        doThrow(new EventDeliveryException("falhou")).doNothing().when(publisher).publish(any());
        when(store.scheduleRetry(eq("e-1"), eq(1), any(), any())).thenReturn(true);
        when(store.markProcessed("e-2", 1, NOW)).thenReturn(true);

        assertEquals(2, dispatcher.dispatchDue());

        verify(store).markProcessed("e-2", 1, NOW);
    }

    @Test
    @DisplayName("a fenced (stale) outcome is ignored without retrying the delivery")
    void fenced() {
        claims(message("e-1", 1));
        when(store.markProcessed("e-1", 1, NOW)).thenReturn(false);

        dispatcher.dispatchDue();

        verify(publisher).publish(any());
        verify(store, never()).scheduleRetry(anyString(), anyInt(), any(), any());
    }

    @Test
    @DisplayName("nothing due: no delivery")
    void emptyBatch() {
        when(store.claim(anyInt(), any(), any())).thenReturn(Collections.emptyList());

        assertEquals(0, dispatcher.dispatchDue());

        verifyNoInteractions(publisher);
    }

    @Test
    @DisplayName("error summaries are capped at 255 characters")
    void summaryLength() {
        StringBuilder longMessage = new StringBuilder();
        for (int i = 0; i < 300; i++) {
            longMessage.append('x');
        }
        assertEquals(255, OutboxDispatcher.summarize(new EventDeliveryException(longMessage.toString())).length());
    }
}
