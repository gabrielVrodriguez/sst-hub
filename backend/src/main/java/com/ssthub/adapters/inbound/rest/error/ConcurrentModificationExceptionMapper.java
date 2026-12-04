package com.ssthub.adapters.inbound.rest.error;

import com.ssthub.application.common.ConcurrentModificationException;

import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/** The record changed since the client loaded it: 409 CONCURRENT_MODIFICATION. */
@Provider
public class ConcurrentModificationExceptionMapper implements ExceptionMapper<ConcurrentModificationException> {

    @Override
    public Response toResponse(ConcurrentModificationException exception) {
        return ErrorResponses.of(Response.Status.CONFLICT,
                new ErrorResponse(ErrorResponse.CONCURRENT_MODIFICATION, exception.getMessage()));
    }
}
