package com.ssthub.adapters.inbound.rest.error;

import com.ssthub.application.common.StateConflictException;

import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/** An action not allowed in the resource's current state: 409 INVALID_STATE_TRANSITION. */
@Provider
public class StateConflictExceptionMapper implements ExceptionMapper<StateConflictException> {

    @Override
    public Response toResponse(StateConflictException exception) {
        return ErrorResponses.of(Response.Status.CONFLICT,
                new ErrorResponse(ErrorResponse.INVALID_STATE_TRANSITION, exception.getMessage()));
    }
}
