package com.ssthub.adapters.inbound.rest.error;

import com.ssthub.domain.DomainValidationException;

import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/** Business invariant violated: 400 VALIDATION_ERROR with the fields reported by the domain. */
@Provider
public class DomainValidationExceptionMapper implements ExceptionMapper<DomainValidationException> {

    @Override
    public Response toResponse(DomainValidationException exception) {
        return ErrorResponses.validation(exception.getViolations());
    }
}
