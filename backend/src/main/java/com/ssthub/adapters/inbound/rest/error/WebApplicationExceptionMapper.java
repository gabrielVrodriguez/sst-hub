package com.ssthub.adapters.inbound.rest.error;

import javax.json.bind.JsonbException;
import javax.ws.rs.ProcessingException;
import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/**
 * Errors raised by the JAX-RS runtime itself (unknown path, method not allowed, unreadable body)
 * rendered in the shared format. A body that cannot be parsed as JSON becomes 400 MALFORMED_REQUEST.
 */
@Provider
public class WebApplicationExceptionMapper implements ExceptionMapper<WebApplicationException> {

    @Override
    public Response toResponse(WebApplicationException exception) {
        int status = exception.getResponse() == null ? 500 : exception.getResponse().getStatus();
        if (status == 400 || isUnreadableBody(exception)) {
            return MalformedRequest.response();
        }
        if (status == 404) {
            return ErrorResponses.of(Response.Status.NOT_FOUND,
                    new ErrorResponse(ErrorResponse.NOT_FOUND, "Recurso não encontrado."));
        }
        Response.StatusType statusType = exception.getResponse().getStatusInfo();
        return Response.status(statusType)
                .type(com.ssthub.adapters.inbound.rest.RestApplication.JSON_UTF8)
                .entity(new ErrorResponse("HTTP_" + status, statusType.getReasonPhrase()))
                .build();
    }

    static boolean isUnreadableBody(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof JsonbException || cause instanceof ProcessingException) {
                return true;
            }
            if (cause.getCause() == cause) {
                break;
            }
        }
        return false;
    }

    /** Shared by the JAX-RS mappers that handle unreadable request bodies. */
    static final class MalformedRequest {

        private MalformedRequest() {
        }

        static Response response() {
            return ErrorResponses.of(Response.Status.BAD_REQUEST,
                    new ErrorResponse(ErrorResponse.MALFORMED_REQUEST, "O corpo da requisição não é um JSON válido."));
        }
    }
}
