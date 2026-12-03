package com.ssthub.application.outbox;

import com.ssthub.application.common.NotFoundException;
import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.application.common.StateConflictException;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import java.time.Clock;
import java.util.EnumMap;
import java.util.Map;

/** Inspection and operation of the outbox: listing, counts, manual retry and the simulated target. */
@ApplicationScoped
public class OutboxService {

    public static final String RESOURCE = "Evento";
    static final String RETRY_NOT_ALLOWED = "Só é possível reprocessar eventos com status \"Falhou\".";

    private OutboxDispatchStore store;
    private TargetSimulation target;
    private Clock clock;

    /** Required by CDI to create the client proxy. */
    protected OutboxService() {
    }

    @Inject
    public OutboxService(OutboxDispatchStore store, TargetSimulation target, Clock clock) {
        this.store = store;
        this.target = target;
        this.clock = clock;
    }

    public PageResult<OutboxEventView> search(OutboxEventStatus status, PageRequest pageRequest) {
        return store.search(status, pageRequest);
    }

    /** Counts for every status (zero included). */
    public Map<OutboxEventStatus, Long> summary() {
        Map<OutboxEventStatus, Long> counts = new EnumMap<>(OutboxEventStatus.class);
        for (OutboxEventStatus status : OutboxEventStatus.values()) {
            counts.put(status, 0L);
        }
        counts.putAll(store.countByStatus());
        return counts;
    }

    /**
     * Makes a FAILED event due again with a new attempt budget.
     *
     * @throws NotFoundException when the event does not exist
     * @throws StateConflictException when the event is not FAILED
     */
    public OutboxEventView retry(String eventId) {
        OutboxEventView event = find(eventId);
        if (event.getStatus() != OutboxEventStatus.FAILED || !store.requeueFailed(eventId, clock.instant())) {
            throw new StateConflictException(RETRY_NOT_ALLOWED);
        }
        return find(eventId);
    }

    public TargetStatus target() {
        return target.status();
    }

    public TargetStatus changeTargetMode(TargetMode mode) {
        target.changeMode(mode);
        return target.status();
    }

    private OutboxEventView find(String eventId) {
        return store.find(eventId).orElseThrow(() -> new NotFoundException(RESOURCE, "Evento não encontrado."));
    }
}
