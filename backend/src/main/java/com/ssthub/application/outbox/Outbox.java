package com.ssthub.application.outbox;

import java.util.Optional;

/**
 * Outbound port of the Transactional Outbox (ADR-003). {@link #append} must join the caller's
 * transaction: the event is committed or rolled back together with the business change.
 */
public interface Outbox {

    /** Stores the event as {@code PENDING} with zero attempts. */
    void append(OutboxEvent event);

    /** The most recent event recorded for the aggregate, if any. */
    Optional<OutboxEventView> latestFor(String aggregateType, Long aggregateId);
}
