package com.ssthub.application.outbox;

/** A delivery to the integration target failed. The message is a short summary without payload. */
public class EventDeliveryException extends RuntimeException {

    public EventDeliveryException(String summary) {
        super(summary);
    }

    public EventDeliveryException(String summary, Throwable cause) {
        super(summary, cause);
    }
}
