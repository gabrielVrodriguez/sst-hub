package com.ssthub.application.outbox;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.transaction.Transactional;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Delivers due outbox events (ADR-009). Runs without a transaction: the claim and each outcome
 * are short transactions in the store, and delivery happens in between, so no lock or connection
 * is held during remote I/O.
 */
@ApplicationScoped
@Transactional(Transactional.TxType.NOT_SUPPORTED)
public class OutboxDispatcher {

    static final int BATCH_SIZE = 20;
    static final Duration LEASE = Duration.ofSeconds(60);
    static final int MAX_ERROR_LENGTH = 255;
    private static final Logger LOG = Logger.getLogger(OutboxDispatcher.class.getName());

    private OutboxDispatchStore store;
    private IntegrationEventPublisher publisher;
    private Clock clock;

    /** Required by CDI to create the client proxy. */
    protected OutboxDispatcher() {
    }

    @Inject
    public OutboxDispatcher(OutboxDispatchStore store, IntegrationEventPublisher publisher, Clock clock) {
        this.store = store;
        this.publisher = publisher;
        this.clock = clock;
    }

    /** Claims and delivers one batch of due events; returns how many were claimed. */
    public int dispatchDue() {
        List<OutboxMessage> claimed = store.claim(BATCH_SIZE, clock.instant(), LEASE);
        for (OutboxMessage message : claimed) {
            deliver(message);
        }
        return claimed.size();
    }

    private void deliver(OutboxMessage message) {
        try {
            publisher.publish(message);
        } catch (RuntimeException failure) {
            recordFailure(message, summarize(failure));
            return;
        }
        if (!store.markProcessed(message.getEventId(), message.getAttempt(), clock.instant())) {
            logFenced(message, "processed");
        }
    }

    private void recordFailure(OutboxMessage message, String error) {
        Instant now = clock.instant();
        Optional<Instant> next = RetryPolicy.nextAttempt(message.getAttempt(), now);
        boolean applied = next.isPresent()
                ? store.scheduleRetry(message.getEventId(), message.getAttempt(), next.get(), error)
                : store.markFailed(message.getEventId(), message.getAttempt(), error);
        if (!applied) {
            logFenced(message, "failed");
        } else if (!next.isPresent()) {
            LOG.log(Level.WARNING, "Outbox event {0} ({1}) failed after {2} attempts", new Object[]{
                    message.getEventId(), message.getEventType(), message.getAttempt()});
        }
    }

    private static void logFenced(OutboxMessage message, String outcome) {
        LOG.log(Level.INFO, "Ignored stale outcome ''{0}'' for outbox event {1}, attempt {2} (reclaimed meanwhile)",
                new Object[]{outcome, message.getEventId(), message.getAttempt()});
    }

    static String summarize(RuntimeException failure) {
        String summary = failure instanceof EventDeliveryException && failure.getMessage() != null
                ? failure.getMessage()
                : "Erro inesperado na entrega: " + failure.getClass().getSimpleName();
        return summary.length() > MAX_ERROR_LENGTH ? summary.substring(0, MAX_ERROR_LENGTH) : summary;
    }
}
