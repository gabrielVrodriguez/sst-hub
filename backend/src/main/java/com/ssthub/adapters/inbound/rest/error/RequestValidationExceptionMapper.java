package com.ssthub.adapters.inbound.rest.error;

import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/** Invalid request shape: 400 VALIDATION_ERROR with every invalid field. */
@Provider
public class RequestValidationExceptionMapper implements ExceptionMapper<RequestValidationException> {

    @Override
    public Response toResponse(RequestValidationException exception) {
        return ErrorResponses.validation(exception.getViolations());
    }
}
