package com.ssthub.adapters.outbound.persistence;

import com.ssthub.application.outbox.Outbox;
import com.ssthub.application.outbox.OutboxEvent;
import com.ssthub.application.outbox.OutboxEventView;

import javax.enterprise.context.ApplicationScoped;
import javax.json.bind.Jsonb;
import javax.json.bind.JsonbBuilder;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.PersistenceException;
import java.util.List;
import java.util.Optional;

/**
 * Outbox adapter on the JTA persistence context: {@link #append} joins the caller's transaction,
 * which is what makes the business change and its event atomic.
 */
@ApplicationScoped
public class JpaOutbox implements Outbox {

    /** Thread-safe and expensive to create: one per application. */
    private static final Jsonb JSON = JsonbBuilder.create();

    @PersistenceContext(unitName = "sst-hub")
    private EntityManager entityManager;

    /** Used by CDI; the container injects the transaction-scoped entity manager. */
    public JpaOutbox() {
    }

    JpaOutbox(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void append(OutboxEvent event) {
        try {
            entityManager.persist(new OutboxEventEntity(event.getEventId(), event.getEventType(), event.getAggregateType(),
                    event.getAggregateId(), JSON.toJson(event.getPayload()), event.getOccurredAt()));
            entityManager.flush();
        } catch (PersistenceException e) {
            throw ConstraintViolations.translate(e);
        }
    }

    @Override
    public Optional<OutboxEventView> latestFor(String aggregateType, Long aggregateId) {
        List<OutboxEventEntity> events = entityManager.createQuery("select e from OutboxEventEntity e"
                        + " where e.aggregateType = :type and e.aggregateId = :id order by e.id desc", OutboxEventEntity.class)
                .setParameter("type", aggregateType)
                .setParameter("id", aggregateId)
                .setMaxResults(1)
                .getResultList();
        return events.isEmpty() ? Optional.empty() : Optional.of(toView(events.get(0)));
    }

    static OutboxEventView toView(OutboxEventEntity entity) {
        return new OutboxEventView(entity.getEventId(), entity.getEventType(), entity.getAggregateType(), entity.getAggregateId(),
                entity.getStatus(), entity.getAttempts(), entity.getLastError(), entity.getCreatedAt(), entity.getNextAttemptAt(),
                entity.getProcessedAt());
    }
}
