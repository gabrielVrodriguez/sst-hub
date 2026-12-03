package com.ssthub.adapters.inbound.rest.error;

import com.ssthub.application.common.ConflictException;

import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/** Uniqueness rule violated: 409 CONFLICT naming the conflicting field. */
@Provider
public class ConflictExceptionMapper implements ExceptionMapper<ConflictException> {

    @Override
    public Response toResponse(ConflictException exception) {
        return ErrorResponses.of(Response.Status.CONFLICT,
                new ErrorResponse(ErrorResponse.CONFLICT, exception.getMessage())
                        .withFieldError(exception.getField(), exception.getMessage()));
    }
}
