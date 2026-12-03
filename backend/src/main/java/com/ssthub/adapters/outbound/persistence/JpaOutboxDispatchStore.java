package com.ssthub.adapters.outbound.persistence;

import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.application.outbox.OutboxDispatchStore;
import com.ssthub.application.outbox.OutboxEventStatus;
import com.ssthub.application.outbox.OutboxEventView;
import com.ssthub.application.outbox.OutboxMessage;

import javax.enterprise.context.ApplicationScoped;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import javax.transaction.Transactional;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Dispatch side of the outbox (ADR-009). Each write is its own short transaction
 * ({@code REQUIRES_NEW}); outcome updates are conditional on the claimed attempt (fencing).
 */
@ApplicationScoped
public class JpaOutboxDispatchStore implements OutboxDispatchStore {

    /**
     * Due events, skipping rows another transaction has locked (MySQL 8 {@code SKIP LOCKED}):
     * concurrent claimers partition the work instead of waiting for each other.
     */
    static final String CLAIM_SQL = "select id from outbox_event"
            + " where (status = 'PENDING' and next_attempt_at <= ?1)"
            + " or (status = 'PROCESSING' and claimed_until < ?1)"
            + " order by id limit ?2 for update skip locked";

    @PersistenceContext(unitName = "sst-hub")
    private EntityManager entityManager;

    /** Used by CDI; the container injects the transaction-scoped entity manager. */
    public JpaOutboxDispatchStore() {
    }

    JpaOutboxDispatchStore(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public List<OutboxMessage> claim(int limit, Instant now, Duration lease) {
        List<?> rows = entityManager.createNativeQuery(CLAIM_SQL)
                .setParameter(1, now)
                .setParameter(2, limit)
                .getResultList();
        if (rows.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> ids = new ArrayList<>(rows.size());
        for (Object row : rows) {
            ids.add(((Number) row).longValue());
        }
        entityManager.createQuery("update OutboxEventEntity e set e.status = :processing, e.attempts = e.attempts + 1,"
                        + " e.claimedUntil = :until where e.id in :ids")
                .setParameter("processing", OutboxEventStatus.PROCESSING)
                .setParameter("until", now.plus(lease))
                .setParameter("ids", ids)
                .executeUpdate();
        entityManager.clear();
        List<OutboxEventEntity> claimed = entityManager.createQuery(
                        "select e from OutboxEventEntity e where e.id in :ids order by e.id", OutboxEventEntity.class)
                .setParameter("ids", ids)
                .getResultList();
        List<OutboxMessage> messages = new ArrayList<>(claimed.size());
        for (OutboxEventEntity event : claimed) {
            messages.add(new OutboxMessage(event.getEventId(), event.getEventType(), event.getAggregateType(),
                    event.getAggregateId(), event.getPayload(), event.getAttempts()));
        }
        return messages;
    }

    @Override
    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public boolean markProcessed(String eventId, int attempt, Instant processedAt) {
        return entityManager.createQuery("update OutboxEventEntity e set e.status = :processed, e.processedAt = :at,"
                        + " e.claimedUntil = null" + FENCE)
                .setParameter("processed", OutboxEventStatus.PROCESSED)
                .setParameter("at", processedAt)
                .setParameter("eventId", eventId)
                .setParameter("processing", OutboxEventStatus.PROCESSING)
                .setParameter("attempt", attempt)
                .executeUpdate() == 1;
    }

    @Override
    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public boolean scheduleRetry(String eventId, int attempt, Instant nextAttemptAt, String lastError) {
        return entityManager.createQuery("update OutboxEventEntity e set e.status = :pending, e.nextAttemptAt = :next,"
                        + " e.lastError = :error, e.claimedUntil = null" + FENCE)
                .setParameter("pending", OutboxEventStatus.PENDING)
                .setParameter("next", nextAttemptAt)
                .setParameter("error", lastError)
                .setParameter("eventId", eventId)
                .setParameter("processing", OutboxEventStatus.PROCESSING)
                .setParameter("attempt", attempt)
                .executeUpdate() == 1;
    }

    @Override
    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public boolean markFailed(String eventId, int attempt, String lastError) {
        return entityManager.createQuery("update OutboxEventEntity e set e.status = :failed, e.lastError = :error,"
                        + " e.claimedUntil = null" + FENCE)
                .setParameter("failed", OutboxEventStatus.FAILED)
                .setParameter("error", lastError)
                .setParameter("eventId", eventId)
                .setParameter("processing", OutboxEventStatus.PROCESSING)
                .setParameter("attempt", attempt)
                .executeUpdate() == 1;
    }

    /** Applies only while the event is still in the claimed attempt. */
    private static final String FENCE = " where e.eventId = :eventId and e.status = :processing and e.attempts = :attempt";

    @Override
    @Transactional(Transactional.TxType.REQUIRES_NEW)
    public boolean requeueFailed(String eventId, Instant now) {
        return entityManager.createQuery("update OutboxEventEntity e set e.status = :pending, e.attempts = 0,"
                        + " e.nextAttemptAt = :now where e.eventId = :eventId and e.status = :failed")
                .setParameter("pending", OutboxEventStatus.PENDING)
                .setParameter("now", now)
                .setParameter("eventId", eventId)
                .setParameter("failed", OutboxEventStatus.FAILED)
                .executeUpdate() == 1;
    }

    @Override
    public Optional<OutboxEventView> find(String eventId) {
        List<OutboxEventEntity> events = entityManager.createQuery(
                        "select e from OutboxEventEntity e where e.eventId = :eventId", OutboxEventEntity.class)
                .setParameter("eventId", eventId)
                .getResultList();
        return events.isEmpty() ? Optional.empty() : Optional.of(JpaOutbox.toView(events.get(0)));
    }

    @Override
    public PageResult<OutboxEventView> search(OutboxEventStatus status, PageRequest pageRequest) {
        String where = status == null ? "" : " where e.status = :status";
        TypedQuery<OutboxEventEntity> query = entityManager.createQuery("select e from OutboxEventEntity e" + where
                + " order by e.id desc", OutboxEventEntity.class);
        TypedQuery<Long> count = entityManager.createQuery("select count(e) from OutboxEventEntity e" + where, Long.class);
        if (status != null) {
            query.setParameter("status", status);
            count.setParameter("status", status);
        }
        List<OutboxEventEntity> rows = query.setFirstResult(pageRequest.getOffset()).setMaxResults(pageRequest.getSize()).getResultList();
        List<OutboxEventView> items = new ArrayList<>(rows.size());
        for (OutboxEventEntity row : rows) {
            items.add(JpaOutbox.toView(row));
        }
        return new PageResult<>(items, pageRequest, count.getSingleResult());
    }

    @Override
    public Map<OutboxEventStatus, Long> countByStatus() {
        Map<OutboxEventStatus, Long> counts = new EnumMap<>(OutboxEventStatus.class);
        for (Object[] row : entityManager.createQuery("select e.status, count(e) from OutboxEventEntity e group by e.status",
                Object[].class).getResultList()) {
            counts.put((OutboxEventStatus) row[0], (Long) row[1]);
        }
        return counts;
    }
}
