package com.ssthub.application.outbox;

/** Delivery status of an outbox event (Blueprint §7.2). */
public enum OutboxEventStatus {
    PENDING,
    PROCESSING,
    PROCESSED,
    FAILED
}
