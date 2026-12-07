package com.ssthub.adapters.outbound.integration;

import com.ssthub.adapters.outbound.persistence.S2220ReceiptStore;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

/** Test access to the receiver from the persistence ITs (other package). */
public final class SimulatedS2220ReceiverAccess {

    private SimulatedS2220ReceiverAccess() {
    }

    public static SimulatedS2220Receiver create(S2220ReceiptStore receipts, Instant now) {
        return new SimulatedS2220Receiver(receipts, Clock.fixed(now, ZoneOffset.UTC));
    }
}
