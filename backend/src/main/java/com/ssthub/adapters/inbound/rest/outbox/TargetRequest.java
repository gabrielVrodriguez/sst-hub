package com.ssthub.adapters.inbound.rest.outbox;

import javax.validation.constraints.NotNull;

/** New mode of the simulated receiver: NORMAL, UNAVAILABLE or ACK_LOST. */
public class TargetRequest {

    @NotNull(message = "O modo é obrigatório.")
    private String mode;

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }
}
