package com.ssthub.adapters.inbound.rest.error;

import com.ssthub.domain.exam.InvalidStateTransitionException;

import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/** Action not allowed from the current status: 409 INVALID_STATE_TRANSITION. */
@Provider
public class InvalidStateTransitionExceptionMapper implements ExceptionMapper<InvalidStateTransitionException> {

    @Override
    public Response toResponse(InvalidStateTransitionException exception) {
        return ErrorResponses.of(Response.Status.CONFLICT,
                new ErrorResponse(ErrorResponse.INVALID_STATE_TRANSITION, exception.getMessage()));
    }
}
