package com.ssthub.adapters.inbound.rest.error;

import javax.ws.rs.ProcessingException;
import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/** The request body could not be read (e.g. invalid JSON or an invalid date): 400 MALFORMED_REQUEST. */
@Provider
public class ProcessingExceptionMapper implements ExceptionMapper<ProcessingException> {

    @Override
    public Response toResponse(ProcessingException exception) {
        return WebApplicationExceptionMapper.MalformedRequest.response();
    }
}
