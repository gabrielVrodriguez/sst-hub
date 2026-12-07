package com.ssthub.adapters.outbound.persistence;

import com.ssthub.adapters.outbound.integration.SimulatedS2220ReceiverAccess;
import com.ssthub.application.common.PageRequest;
import com.ssthub.application.outbox.EventDeliveryException;
import com.ssthub.application.outbox.OutboxEvent;
import com.ssthub.application.outbox.OutboxEventStatus;
import com.ssthub.application.outbox.OutboxEventView;
import com.ssthub.application.outbox.OutboxMessage;
import com.ssthub.application.outbox.TargetMode;
import com.ssthub.application.outbox.TargetSimulation;
import com.ssthub.application.outbox.IntegrationEventPublisher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.persistence.EntityManager;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutboxDispatchIT extends PersistenceIT {

    private static final Instant NOW = Instant.parse("2026-12-03T15:00:00Z");
    private static final Duration LEASE = Duration.ofSeconds(60);

    private static String event(long aggregateId, Instant dueAt) {
        OutboxEvent event = OutboxEvent.create("ASO_ISSUED", "ASO", aggregateId, dueAt,
                Collections.<String, Object>singletonMap("asoId", aggregateId));
        inTransaction(em -> {
            new JpaOutbox(em).append(event);
            return null;
        });
        return event.getEventId();
    }

    /** A boolean outcome of work in its own transaction (keeps Java 8 inference unambiguous in assertions). */
    private static boolean holds(Function<EntityManager, Boolean> work) {
        return inTransaction(work);
    }

    private static List<OutboxMessage> claim(int limit, Instant now) {
        return inTransaction(em -> new JpaOutboxDispatchStore(em).claim(limit, now, LEASE));
    }

    private static OutboxEventView view(String eventId) {
        return inTransaction(em -> new JpaOutboxDispatchStore(em).find(eventId)).orElseThrow(AssertionError::new);
    }

    @Test
    @DisplayName("claiming takes only due events, marks them PROCESSING, counts the attempt and returns the payload")
    void claimDueEvents() {
        String due = event(1, NOW.minusSeconds(10));
        String later = event(2, NOW.plusSeconds(60));

        List<OutboxMessage> claimed = claim(10, NOW);

        assertEquals(1, claimed.size());
        assertEquals(due, claimed.get(0).getEventId());
        assertEquals(1, claimed.get(0).getAttempt());
        assertEquals("{\"asoId\": 1}", claimed.get(0).getPayload());
        assertEquals(OutboxEventStatus.PROCESSING, view(due).getStatus());
        assertEquals(OutboxEventStatus.PENDING, view(later).getStatus());
        assertTrue(claim(10, NOW).isEmpty(), "claimed events are not claimed again while leased");
    }

    @Test
    @DisplayName("two concurrent claims get disjoint events (SKIP LOCKED) instead of waiting for each other")
    void concurrentClaimsAreDisjoint() throws Exception {
        Set<String> all = new HashSet<>();
        for (int i = 1; i <= 6; i++) {
            all.add(event(i, NOW.minusSeconds(10)));
        }
        CountDownLatch firstClaimed = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CompletableFuture<List<OutboxMessage>> first = CompletableFuture.supplyAsync(() -> {
            EntityManager em = newEntityManager();
            try {
                em.getTransaction().begin();
                List<OutboxMessage> claimed = new JpaOutboxDispatchStore(em).claim(3, NOW, LEASE);
                firstClaimed.countDown();
                release.await(30, TimeUnit.SECONDS);
                em.getTransaction().commit();
                return claimed;
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            } finally {
                em.close();
            }
        });
        assertTrue(firstClaimed.await(30, TimeUnit.SECONDS));

        List<OutboxMessage> second = claim(10, NOW);
        release.countDown();
        List<OutboxMessage> firstClaims = first.get(30, TimeUnit.SECONDS);

        Set<String> firstIds = firstClaims.stream().map(OutboxMessage::getEventId).collect(Collectors.toSet());
        Set<String> secondIds = second.stream().map(OutboxMessage::getEventId).collect(Collectors.toSet());
        assertEquals(3, firstIds.size());
        assertEquals(3, secondIds.size());
        assertTrue(Collections.disjoint(firstIds, secondIds));
        Set<String> union = new HashSet<>(firstIds);
        union.addAll(secondIds);
        assertEquals(all, union);
    }

    @Test
    @DisplayName("an event whose lease expired is claimed again with the next attempt number")
    void leaseExpiry() {
        String id = event(1, NOW);
        claim(10, NOW);

        assertTrue(claim(10, NOW.plusSeconds(30)).isEmpty());
        List<OutboxMessage> reclaimed = claim(10, NOW.plusSeconds(61));

        assertEquals(1, reclaimed.size());
        assertEquals(id, reclaimed.get(0).getEventId());
        assertEquals(2, reclaimed.get(0).getAttempt());
    }

    @Test
    @DisplayName("a stale attempt cannot record its outcome after the event was reclaimed (fencing)")
    void fencing() {
        String id = event(1, NOW);
        claim(10, NOW);
        claim(10, NOW.plusSeconds(61));

        assertFalse(holds(em -> new JpaOutboxDispatchStore(em).markProcessed(id, 1, NOW.plusSeconds(62))));
        assertEquals(OutboxEventStatus.PROCESSING, view(id).getStatus());
        assertTrue(holds(em -> new JpaOutboxDispatchStore(em).markProcessed(id, 2, NOW.plusSeconds(63))));

        OutboxEventView processed = view(id);
        assertEquals(OutboxEventStatus.PROCESSED, processed.getStatus());
        assertEquals(2, processed.getAttempts());
        assertEquals(NOW.plusSeconds(63), processed.getProcessedAt());
    }

    @Test
    @DisplayName("retry scheduling, terminal failure and manual requeue")
    void retryLifecycle() {
        String id = event(1, NOW);
        claim(10, NOW);
        assertTrue(holds(em -> new JpaOutboxDispatchStore(em).scheduleRetry(id, 1, NOW.plusSeconds(2), "Destino indisponível.")));

        OutboxEventView retrying = view(id);
        assertEquals(OutboxEventStatus.PENDING, retrying.getStatus());
        assertEquals(NOW.plusSeconds(2), retrying.getNextAttemptAt());
        assertEquals("Destino indisponível.", retrying.getLastError());
        assertTrue(claim(10, NOW.plusSeconds(1)).isEmpty(), "not due before the backoff");
        assertEquals(2, claim(10, NOW.plusSeconds(3)).get(0).getAttempt());

        assertTrue(holds(em -> new JpaOutboxDispatchStore(em).markFailed(id, 2, "Falhou de novo.")));
        assertEquals(OutboxEventStatus.FAILED, view(id).getStatus());
        assertTrue(claim(10, NOW.plusSeconds(3600)).isEmpty(), "FAILED is terminal for the dispatcher");

        assertTrue(holds(em -> new JpaOutboxDispatchStore(em).requeueFailed(id, NOW.plusSeconds(10))));
        OutboxEventView requeued = view(id);
        assertEquals(OutboxEventStatus.PENDING, requeued.getStatus());
        assertEquals(0, requeued.getAttempts());
        assertFalse(holds(em -> new JpaOutboxDispatchStore(em).requeueFailed(id, NOW.plusSeconds(11))),
                "only FAILED events can be requeued");
    }

    @Test
    @DisplayName("events are listed newest first, filtered by status, and counted per status")
    void listAndCount() {
        String first = event(1, NOW);
        String second = event(2, NOW);
        claim(1, NOW);

        List<OutboxEventView> all = inTransaction(em -> new JpaOutboxDispatchStore(em).search(null, new PageRequest(0, 10))).getItems();
        List<OutboxEventView> pending = inTransaction(em -> new JpaOutboxDispatchStore(em)
                .search(OutboxEventStatus.PENDING, new PageRequest(0, 10))).getItems();

        assertEquals(second, all.get(0).getEventId());
        assertEquals(1, pending.size());
        assertEquals(second, pending.get(0).getEventId());
        assertEquals(Long.valueOf(1), inTransaction(em -> new JpaOutboxDispatchStore(em).countByStatus()).get(OutboxEventStatus.PROCESSING));
        assertNull(view(first).getProcessedAt());
    }

    @Test
    @DisplayName("the receiver applies each event once and counts duplicate deliveries")
    void idempotentReceipt() {
        assertTrue(holds(em -> new S2220ReceiptStore(em).record("e-1", "ASO_ISSUED", 7L, NOW)));
        assertFalse(holds(em -> new S2220ReceiptStore(em).record("e-1", "ASO_ISSUED", 7L, NOW.plusSeconds(5))));
        assertTrue(holds(em -> new S2220ReceiptStore(em).record("e-2", "ASO_ISSUED", 8L, NOW)));

        long[] counters = inTransaction(em -> new S2220ReceiptStore(em).counters());
        assertEquals(2, counters[0]);
        assertEquals(1, counters[1]);
    }

    @Test
    @DisplayName("ACK_LOST: the first delivery is applied but reported failed; the retry is a recognized duplicate")
    void ackLost() {
        OutboxMessage first = new OutboxMessage("e-9", "ASO_ISSUED", "ASO", 9L, "{}", 1);
        OutboxMessage retry = new OutboxMessage("e-9", "ASO_ISSUED", "ASO", 9L, "{}", 2);

        long[] counters = inTransaction(em -> {
            S2220ReceiptStore receipts = new S2220ReceiptStore(em);
            IntegrationEventPublisher receiver = SimulatedS2220ReceiverAccess.create(receipts, NOW);
            ((TargetSimulation) receiver).changeMode(TargetMode.ACK_LOST);
            assertThrows(EventDeliveryException.class, () -> receiver.publish(first));
            receiver.publish(retry);
            return receipts.counters();
        });

        assertEquals(1, counters[0]);
        assertEquals(1, counters[1]);
    }

    @Test
    @DisplayName("UNAVAILABLE: deliveries fail before anything is applied")
    void unavailable() {
        long[] counters = inTransaction(em -> {
            S2220ReceiptStore receipts = new S2220ReceiptStore(em);
            IntegrationEventPublisher receiver = SimulatedS2220ReceiverAccess.create(receipts, NOW);
            ((TargetSimulation) receiver).changeMode(TargetMode.UNAVAILABLE);
            EventDeliveryException error = assertThrows(EventDeliveryException.class,
                    () -> receiver.publish(new OutboxMessage("e-1", "ASO_ISSUED", "ASO", 1L, "{}", 1)));
            assertEquals("Destino indisponível (simulado).", error.getMessage());
            return receipts.counters();
        });

        assertEquals(0, counters[0]);
    }
}
