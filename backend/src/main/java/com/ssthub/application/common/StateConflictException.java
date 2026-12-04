package com.ssthub.application.common;

/** An action is not allowed in the resource's current state (HTTP 409 INVALID_STATE_TRANSITION). */
public class StateConflictException extends RuntimeException {

    public StateConflictException(String message) {
        super(message);
    }
}
