package com.ssthub.application.common;

/** The requested record does not exist. */
public class NotFoundException extends RuntimeException {

    private final String resource;

    public NotFoundException(String resource, Object id) {
        super(resource + " " + id + " não encontrado(a).");
        this.resource = resource;
    }

    public String getResource() {
        return resource;
    }
}
