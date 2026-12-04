package com.ssthub.adapters.inbound.rest.error;

import com.ssthub.application.exam.ClinicIntegrationException;
import com.ssthub.application.exam.ClinicInvalidResponseException;
import com.ssthub.application.exam.ClinicUnavailableException;

import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/**
 * Clinic integration failures: 422 CLINIC_REFERENCE_NOT_FOUND, 503 CLINIC_UNAVAILABLE and
 * 502 CLINIC_INVALID_RESPONSE. Messages are user-facing; technical causes stay in the request log.
 */
@Provider
public class ClinicIntegrationExceptionMapper implements ExceptionMapper<ClinicIntegrationException> {

    static final int UNPROCESSABLE_ENTITY = 422;

    @Override
    public Response toResponse(ClinicIntegrationException exception) {
        if (exception instanceof ClinicUnavailableException) {
            return ErrorResponses.of(Response.Status.SERVICE_UNAVAILABLE,
                    new ErrorResponse(ErrorResponse.CLINIC_UNAVAILABLE, exception.getMessage()));
        }
        if (exception instanceof ClinicInvalidResponseException) {
            return ErrorResponses.of(Response.Status.BAD_GATEWAY,
                    new ErrorResponse(ErrorResponse.CLINIC_INVALID_RESPONSE, exception.getMessage()));
        }
        return ErrorResponses.of(UNPROCESSABLE_ENTITY,
                new ErrorResponse(ErrorResponse.CLINIC_REFERENCE_NOT_FOUND, exception.getMessage()));
    }
}
