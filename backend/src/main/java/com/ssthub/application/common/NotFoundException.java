package com.ssthub.application.common;

/** The requested record does not exist. */
public class NotFoundException extends RuntimeException {

    private final String resource;

    /**
     * @param resource resource type (e.g. "Empresa")
     * @param message  user-facing message with correct grammatical agreement (e.g. "Empresa não encontrada.")
     */
    public NotFoundException(String resource, String message) {
        super(message);
        this.resource = resource;
    }

    public String getResource() {
        return resource;
    }
}
