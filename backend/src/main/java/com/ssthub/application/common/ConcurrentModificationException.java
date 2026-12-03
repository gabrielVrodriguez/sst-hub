package com.ssthub.application.common;

/** The record changed since the client loaded it (stale version or a lost optimistic-locking race). */
public class ConcurrentModificationException extends RuntimeException {

    public ConcurrentModificationException(String message) {
        super(message);
    }
}
