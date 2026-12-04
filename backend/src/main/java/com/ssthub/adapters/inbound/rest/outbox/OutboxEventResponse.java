package com.ssthub.adapters.inbound.rest.outbox;

import com.ssthub.application.outbox.OutboxEventView;

import java.time.Instant;

/** An outbox event with its delivery state (no payload: it is visible to the receiver only). */
public class OutboxEventResponse {

    private String eventId;
    private String eventType;
    private String aggregateType;
    private Long aggregateId;
    private String status;
    private int attempts;
    private String lastError;
    private Instant createdAt;
    private Instant nextAttemptAt;
    private Instant processedAt;

    public static OutboxEventResponse from(OutboxEventView view) {
        OutboxEventResponse response = new OutboxEventResponse();
        response.eventId = view.getEventId();
        response.eventType = view.getEventType();
        response.aggregateType = view.getAggregateType();
        response.aggregateId = view.getAggregateId();
        response.status = view.getStatus().name();
        response.attempts = view.getAttempts();
        response.lastError = view.getLastError();
        response.createdAt = view.getCreatedAt();
        response.nextAttemptAt = view.getNextAttemptAt();
        response.processedAt = view.getProcessedAt();
        return response;
    }

    public String getEventId() {
        return eventId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getAggregateType() {
        return aggregateType;
    }

    public Long getAggregateId() {
        return aggregateId;
    }

    public String getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public String getLastError() {
        return lastError;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    /** Only meaningful while PENDING. */
    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }
}
