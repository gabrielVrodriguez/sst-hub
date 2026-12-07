package com.ssthub.adapters.outbound.integration;

import com.ssthub.adapters.outbound.persistence.S2220ReceiptStore;
import com.ssthub.application.outbox.EventDeliveryException;
import com.ssthub.application.outbox.IntegrationEventPublisher;
import com.ssthub.application.outbox.OutboxMessage;
import com.ssthub.application.outbox.TargetMode;
import com.ssthub.application.outbox.TargetSimulation;
import com.ssthub.application.outbox.TargetStatus;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import java.time.Clock;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Simulated eSocial S-2220 receiver (Blueprint §10.3: no official layout or transmission). It is an
 * idempotent consumer: each event id is applied once and repeated deliveries are only counted.
 *
 * <p>Simulation modes make failures reproducible on demand: {@code UNAVAILABLE} rejects every
 * delivery; {@code ACK_LOST} applies the first delivery of an event and then reports a failure, as
 * if the acknowledgement were lost, so the retry arrives as a duplicate.
 */
@ApplicationScoped
public class SimulatedS2220Receiver implements IntegrationEventPublisher, TargetSimulation {

    static final String UNAVAILABLE_MESSAGE = "Destino indisponível (simulado).";
    static final String ACK_LOST_MESSAGE = "Confirmação do destino perdida (simulado).";

    private final AtomicReference<TargetMode> mode = new AtomicReference<>(TargetMode.NORMAL);
    private S2220ReceiptStore receipts;
    private Clock clock;

    /** Required by CDI to create the client proxy. */
    protected SimulatedS2220Receiver() {
    }

    @Inject
    public SimulatedS2220Receiver(S2220ReceiptStore receipts, Clock clock) {
        this.receipts = receipts;
        this.clock = clock;
    }

    @Override
    public void publish(OutboxMessage message) {
        TargetMode current = mode.get();
        if (current == TargetMode.UNAVAILABLE) {
            throw new EventDeliveryException(UNAVAILABLE_MESSAGE);
        }
        receipts.record(message.getEventId(), message.getEventType(), message.getAggregateId(), clock.instant());
        if (current == TargetMode.ACK_LOST && message.getAttempt() == 1) {
            throw new EventDeliveryException(ACK_LOST_MESSAGE);
        }
    }

    @Override
    public TargetStatus status() {
        long[] counters = receipts.counters();
        return new TargetStatus(mode.get(), counters[0], counters[1]);
    }

    @Override
    public void changeMode(TargetMode newMode) {
        mode.set(newMode);
    }
}
