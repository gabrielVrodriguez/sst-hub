package com.ssthub.adapters.outbound.persistence;

import javax.enterprise.context.ApplicationScoped;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.transaction.Transactional;
import java.time.Instant;

/**
 * Receipts of the simulated S-2220 receiver, keyed by event id: recording the same event again
 * only counts a duplicate delivery (idempotent consumer). Each record commits on its own
 * ({@code REQUIRES_NEW}), like an independent system would.
 */
@ApplicationScoped
public class S2220ReceiptStore {

    static final String RECORD_SQL = "insert into s2220_receipt (event_id, event_type, aggregate_id, received_at, duplicate_deliveries)"
            + " values (?1, ?2, ?3, ?4, 0) on duplicate key update duplicate_deliveries = duplicate_deliveries + 1";

    @PersistenceContext(unitName = "sst-hub")
    private EntityManager entityManager;

    /** Used by CDI; the container injects the transaction-scoped entity manager. */
    public S2220ReceiptStore() {
    }

    S2220ReceiptStore(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /** Applies the event once; returns true when it was new and false for a duplicate delivery. */
    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public boolean record(String eventId, String eventType, Long aggregateId, Instant receivedAt) {
        // MySQL reports 1 affected row for an insert and 2 for an update through ON DUPLICATE KEY.
        return entityManager.createNativeQuery(RECORD_SQL)
                .setParameter(1, eventId)
                .setParameter(2, eventType)
                .setParameter(3, aggregateId)
                .setParameter(4, receivedAt)
                .executeUpdate() == 1;
    }

    /** {received, duplicatesIgnored}. */
    @Transactional(Transactional.TxType.SUPPORTS)
    public long[] counters() {
        Object[] row = (Object[]) entityManager.createNativeQuery(
                "select count(*), coalesce(sum(duplicate_deliveries), 0) from s2220_receipt").getSingleResult();
        return new long[]{((Number) row[0]).longValue(), ((Number) row[1]).longValue()};
    }
}
