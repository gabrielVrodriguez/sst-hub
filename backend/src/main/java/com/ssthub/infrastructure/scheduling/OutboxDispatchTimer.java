package com.ssthub.infrastructure.scheduling;

import com.ssthub.application.outbox.OutboxDispatcher;

import javax.ejb.Schedule;
import javax.ejb.Singleton;
import javax.ejb.TransactionAttribute;
import javax.ejb.TransactionAttributeType;
import javax.inject.Inject;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Container-managed trigger of the outbox dispatcher (ADR-009): a non-persistent EJB timer every
 * 2 seconds. It runs without a transaction; the dispatcher opens short ones itself. WildFly skips a
 * fire while the previous one is still running, and the claim keeps several nodes from
 * processing the same events.
 */
@Singleton
public class OutboxDispatchTimer {

    private static final Logger LOG = Logger.getLogger(OutboxDispatchTimer.class.getName());

    @Inject
    private OutboxDispatcher dispatcher;

    @Schedule(second = "*/2", minute = "*", hour = "*", persistent = false, info = "outbox-dispatch")
    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public void dispatch() {
        try {
            int claimed = dispatcher.dispatchDue();
            if (claimed > 0) {
                LOG.log(Level.FINE, "Outbox dispatch claimed {0} event(s)", claimed);
            }
        } catch (RuntimeException e) {
            // Keep the timer alive: the next fire retries; event state is already safe in the database.
            LOG.log(Level.WARNING, "Outbox dispatch run failed: " + e.getClass().getSimpleName(), e);
        }
    }
}
