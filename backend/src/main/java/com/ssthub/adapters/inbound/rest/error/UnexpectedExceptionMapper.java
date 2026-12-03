package com.ssthub.adapters.inbound.rest.error;

import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Anything unexpected: 500 INTERNAL_ERROR with a correlation id. Details go only to the server
 * log under that id; the client never sees stack traces or internal class names.
 */
@Provider
public class UnexpectedExceptionMapper implements ExceptionMapper<Throwable> {

    private static final Logger LOG = Logger.getLogger(UnexpectedExceptionMapper.class.getName());

    @Override
    public Response toResponse(Throwable exception) {
        String correlationId = UUID.randomUUID().toString();
        LOG.log(Level.SEVERE, "Unexpected error [correlationId=" + correlationId + "]", exception);
        return ErrorResponses.of(Response.Status.INTERNAL_SERVER_ERROR,
                new ErrorResponse(ErrorResponse.INTERNAL_ERROR,
                        "Erro inesperado. Código de referência: " + correlationId + "."));
    }
}
