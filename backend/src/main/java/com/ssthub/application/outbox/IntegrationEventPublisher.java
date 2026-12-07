package com.ssthub.application.outbox;

/**
 * Outbound port that delivers an outbox event to the integrated systems (today a simulated
 * S-2220 receiver; an SQS adapter would implement the same port). Delivery is at-least-once:
 * implementations must tolerate receiving the same event id more than once.
 */
public interface IntegrationEventPublisher {

    /**
     * Delivers the message; returning normally means the target acknowledged it.
     *
     * @throws EventDeliveryException (or any runtime exception) when the delivery failed
     */
    void publish(OutboxMessage message);
}
