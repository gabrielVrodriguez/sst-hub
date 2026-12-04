package com.ssthub.adapters.inbound.rest.error;

import com.ssthub.application.common.ConflictException;
import com.ssthub.application.common.NotFoundException;
import com.ssthub.domain.DomainValidationException;
import com.ssthub.domain.FieldViolation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.json.bind.JsonbException;
import javax.ws.rs.BadRequestException;
import javax.ws.rs.NotAllowedException;
import javax.ws.rs.ProcessingException;
import javax.ws.rs.core.Response;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExceptionMappersTest {

    private static ErrorResponse body(Response response) {
        return (ErrorResponse) response.getEntity();
    }

    @Test
    @DisplayName("request validation: 400 VALIDATION_ERROR listing every field")
    void requestValidation() {
        Response response = new RequestValidationExceptionMapper().toResponse(new RequestValidationException(Arrays.asList(
                new FieldViolation("cnpj", "CNPJ inválido."), new FieldViolation("legalName", "Razão social é obrigatória."))));

        assertEquals(400, response.getStatus());
        assertEquals("VALIDATION_ERROR", body(response).getCode());
        assertEquals(2, body(response).getFieldErrors().size());
        assertEquals("cnpj", body(response).getFieldErrors().get(0).getField());
    }

    @Test
    @DisplayName("domain validation: 400 VALIDATION_ERROR with the domain fields")
    void domainValidation() {
        Response response = new DomainValidationExceptionMapper()
                .toResponse(DomainValidationException.of("admissionDate", "Idade mínima."));

        assertEquals(400, response.getStatus());
        assertEquals("admissionDate", body(response).getFieldErrors().get(0).getField());
    }

    @Test
    @DisplayName("not found: 404 NOT_FOUND naming the resource")
    void notFound() {
        Response response = new NotFoundExceptionMapper().toResponse(new NotFoundException("Empresa", "Empresa não encontrada."));

        assertEquals(404, response.getStatus());
        assertEquals("NOT_FOUND", body(response).getCode());
        assertEquals("Empresa não encontrada.", body(response).getMessage());
    }

    @Test
    @DisplayName("conflict: 409 CONFLICT naming the field")
    void conflict() {
        Response response = new ConflictExceptionMapper().toResponse(new ConflictException("cnpj", "Já existe."));

        assertEquals(409, response.getStatus());
        assertEquals("CONFLICT", body(response).getCode());
        assertEquals("cnpj", body(response).getFieldErrors().get(0).getField());
    }

    @Test
    @DisplayName("invalid state transition: 409 INVALID_STATE_TRANSITION with the pt-BR message")
    void invalidStateTransition() {
        Response response = new InvalidStateTransitionExceptionMapper().toResponse(
                new com.ssthub.domain.exam.InvalidStateTransitionException(com.ssthub.domain.exam.ExamStatus.CANCELLED, "reagendar um exame"));

        assertEquals(409, response.getStatus());
        assertEquals("INVALID_STATE_TRANSITION", body(response).getCode());
        assertEquals("Não é possível reagendar um exame com status \"Cancelado\".", body(response).getMessage());
    }

    @Test
    @DisplayName("concurrent modification: 409 CONCURRENT_MODIFICATION")
    void concurrentModification() {
        Response response = new ConcurrentModificationExceptionMapper().toResponse(
                new com.ssthub.application.common.ConcurrentModificationException("Recarregue."));

        assertEquals(409, response.getStatus());
        assertEquals("CONCURRENT_MODIFICATION", body(response).getCode());
    }

    @Test
    @DisplayName("clinic failures: 422 not found, 503 unavailable, 502 invalid response")
    void clinicFailures() {
        ClinicIntegrationExceptionMapper mapper = new ClinicIntegrationExceptionMapper();

        Response notFound = mapper.toResponse(new com.ssthub.application.exam.ClinicReferenceNotFoundException());
        Response unavailable = mapper.toResponse(new com.ssthub.application.exam.ClinicUnavailableException("SocketTimeoutException"));
        Response invalid = mapper.toResponse(new com.ssthub.application.exam.ClinicInvalidResponseException("sem conclusão"));

        assertEquals(422, notFound.getStatus());
        assertEquals("CLINIC_REFERENCE_NOT_FOUND", body(notFound).getCode());
        assertEquals(503, unavailable.getStatus());
        assertEquals("CLINIC_UNAVAILABLE", body(unavailable).getCode());
        assertFalse(body(unavailable).getMessage().contains("SocketTimeoutException"));
        assertEquals(502, invalid.getStatus());
        assertEquals("CLINIC_INVALID_RESPONSE", body(invalid).getCode());
    }

    @Test
    @DisplayName("state conflict outside the domain (e.g. retrying a processed event): 409 INVALID_STATE_TRANSITION")
    void stateConflict() {
        Response response = new StateConflictExceptionMapper().toResponse(
                new com.ssthub.application.common.StateConflictException("Só é possível reprocessar eventos com status \"Falhou\"."));

        assertEquals(409, response.getStatus());
        assertEquals("INVALID_STATE_TRANSITION", body(response).getCode());
    }

    @Test
    @DisplayName("unreadable body: 400 MALFORMED_REQUEST, both as ProcessingException and as BadRequestException")
    void malformedRequest() {
        Response processing = new ProcessingExceptionMapper().toResponse(new ProcessingException(new JsonbException("bad")));
        Response badRequest = new WebApplicationExceptionMapper().toResponse(new BadRequestException(new JsonbException("bad")));

        assertEquals(400, processing.getStatus());
        assertEquals("MALFORMED_REQUEST", body(processing).getCode());
        assertEquals(400, badRequest.getStatus());
        assertEquals("MALFORMED_REQUEST", body(badRequest).getCode());
    }

    @Test
    @DisplayName("other runtime errors keep their status in the shared format")
    void otherWebApplicationErrors() {
        Response unknownPath = new WebApplicationExceptionMapper().toResponse(new javax.ws.rs.NotFoundException());
        Response wrongMethod = new WebApplicationExceptionMapper().toResponse(new NotAllowedException("GET"));

        assertEquals(404, unknownPath.getStatus());
        assertEquals("NOT_FOUND", body(unknownPath).getCode());
        assertEquals(405, wrongMethod.getStatus());
        assertEquals("HTTP_405", body(wrongMethod).getCode());
    }

    @Test
    @DisplayName("unexpected error: 500 INTERNAL_ERROR with a correlation id and no internal details")
    void unexpected() {
        Response response = new UnexpectedExceptionMapper()
                .toResponse(new IllegalStateException("jdbc:mysql://secret-host password=x"));

        assertEquals(500, response.getStatus());
        assertEquals("INTERNAL_ERROR", body(response).getCode());
        assertTrue(body(response).getMessage().startsWith("Erro inesperado. Código de referência: "));
        assertFalse(body(response).getMessage().contains("secret"));
        assertFalse(body(response).getMessage().contains("IllegalStateException"));
    }
}
