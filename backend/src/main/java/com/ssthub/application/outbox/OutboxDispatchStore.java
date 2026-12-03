package com.ssthub.application.outbox;

import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Outbound port for dispatching outbox events. Every write runs in its own short transaction, and
 * outcome updates are fenced by the attempt number: they apply only while the event is still
 * {@code PROCESSING} in that attempt, and report whether they did.
 */
public interface OutboxDispatchStore {

    /**
     * Claims up to {@code limit} due events (PENDING and due, or PROCESSING with an expired lease)
     * without waiting for rows claimed concurrently, marks them PROCESSING, increments their
     * attempts and leases them until {@code now + lease}.
     */
    List<OutboxMessage> claim(int limit, Instant now, Duration lease);

    boolean markProcessed(String eventId, int attempt, Instant processedAt);

    boolean scheduleRetry(String eventId, int attempt, Instant nextAttemptAt, String lastError);

    boolean markFailed(String eventId, int attempt, String lastError);

    /** FAILED → PENDING, due at {@code now}, with a new attempt budget; false if the event is not FAILED. */
    boolean requeueFailed(String eventId, Instant now);

    Optional<OutboxEventView> find(String eventId);

    /** Events, newest first; {@code status} null means any. */
    PageResult<OutboxEventView> search(OutboxEventStatus status, PageRequest pageRequest);

    Map<OutboxEventStatus, Long> countByStatus();
}
