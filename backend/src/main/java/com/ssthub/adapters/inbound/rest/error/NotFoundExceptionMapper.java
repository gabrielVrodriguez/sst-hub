package com.ssthub.adapters.inbound.rest.error;

import com.ssthub.application.common.NotFoundException;

import javax.ws.rs.core.Response;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

/** Unknown record: 404 NOT_FOUND naming the resource type. */
@Provider
public class NotFoundExceptionMapper implements ExceptionMapper<NotFoundException> {

    @Override
    public Response toResponse(NotFoundException exception) {
        return ErrorResponses.of(Response.Status.NOT_FOUND,
                new ErrorResponse(ErrorResponse.NOT_FOUND, exception.getResource() + " não encontrado(a)."));
    }
}
