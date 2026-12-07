package com.ssthub.application.aso;

import com.ssthub.application.outbox.OutboxEventView;
import com.ssthub.domain.aso.Aso;

/** An ASO with the delivery state of its integration event. */
public final class AsoDetails {

    private final Aso aso;
    private final OutboxEventView event;

    public AsoDetails(Aso aso, OutboxEventView event) {
        this.aso = aso;
        this.event = event;
    }

    public Aso getAso() {
        return aso;
    }

    /** The {@code ASO_ISSUED} event; null only for data created outside the issuance use case. */
    public OutboxEventView getEvent() {
        return event;
    }
}
