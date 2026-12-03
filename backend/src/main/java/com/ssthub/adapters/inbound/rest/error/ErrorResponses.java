package com.ssthub.adapters.inbound.rest.error;

import com.ssthub.domain.FieldViolation;

import com.ssthub.adapters.inbound.rest.RestApplication;
import javax.ws.rs.core.Response;
import java.util.List;

/** Builds JSON error responses in the shared format. */
final class ErrorResponses {

    static final String INVALID_FIELDS_MESSAGE = "Existem campos inválidos.";

    private ErrorResponses() {
    }

    static Response of(Response.Status status, ErrorResponse body) {
        return of(status.getStatusCode(), body);
    }

    /** For statuses without a JAX-RS 2.1 constant (e.g. 422). */
    static Response of(int status, ErrorResponse body) {
        return Response.status(status).type(RestApplication.JSON_UTF8).entity(body).build();
    }

    static Response validation(List<FieldViolation> violations) {
        ErrorResponse body = new ErrorResponse(ErrorResponse.VALIDATION_ERROR, INVALID_FIELDS_MESSAGE);
        for (FieldViolation violation : violations) {
            body.withFieldError(violation.getField(), violation.getMessage());
        }
        return of(Response.Status.BAD_REQUEST, body);
    }
}
