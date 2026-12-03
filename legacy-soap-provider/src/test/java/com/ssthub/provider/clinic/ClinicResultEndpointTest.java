package com.ssthub.provider.clinic;

import com.ssthub.provider.clinic.contract.ClinicReferenceNotFoundException;
import com.ssthub.provider.clinic.contract.ExamResult;
import com.ssthub.provider.clinic.contract.PingResult;
import com.ssthub.provider.clinic.contract.ProfessionalConclusion;
import com.ssthub.provider.clinic.contract.ResultStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ClinicResultEndpointTest {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");

    private ClinicResultEndpoint endpoint;

    @BeforeEach
    void setUp() {
        endpoint = new ClinicResultEndpoint(new SyntheticResultCatalog(), Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("ping reports OK and the current server time")
    void pingReportsOkAndServerTime() {
        PingResult result = endpoint.ping();

        assertEquals("OK", result.getStatus());
        assertEquals(NOW.toEpochMilli(), result.getServerTime().toGregorianCalendar().getTimeInMillis());
    }

    @Test
    @DisplayName("a fit reference returns COMPLETED with conclusion FIT and full result data")
    void fitReferenceReturnsCompletedFit() throws ClinicReferenceNotFoundException {
        ExamResult result = endpoint.getExamResult(SyntheticResultCatalog.FIT_REFERENCE);

        assertEquals(SyntheticResultCatalog.FIT_REFERENCE, result.getExternalReference());
        assertEquals(ResultStatus.COMPLETED, result.getResultStatus());
        assertEquals(ProfessionalConclusion.FIT, result.getProfessionalConclusion());
        assertEquals(Instant.parse("2026-11-20T09:15:00Z").toEpochMilli(),
                result.getResultTimestamp().toGregorianCalendar().getTimeInMillis());
        assertEquals("PRF-SYN-0001", result.getProfessionalId());
    }

    @Test
    @DisplayName("an unfit reference returns COMPLETED with conclusion UNFIT")
    void unfitReferenceReturnsCompletedUnfit() throws ClinicReferenceNotFoundException {
        ExamResult result = endpoint.getExamResult(SyntheticResultCatalog.UNFIT_REFERENCE);

        assertEquals(ResultStatus.COMPLETED, result.getResultStatus());
        assertEquals(ProfessionalConclusion.UNFIT, result.getProfessionalConclusion());
    }

    @Test
    @DisplayName("a pending reference returns PENDING without conclusion")
    void pendingReferenceReturnsPendingWithoutConclusion() throws ClinicReferenceNotFoundException {
        ExamResult result = endpoint.getExamResult(SyntheticResultCatalog.PENDING_REFERENCE);

        assertEquals(ResultStatus.PENDING, result.getResultStatus());
        assertNull(result.getProfessionalConclusion());
        assertNull(result.getResultTimestamp());
        assertNull(result.getProfessionalId());
    }

    @Test
    @DisplayName("an unknown reference raises the reference-not-found fault carrying the reference")
    void unknownReferenceRaisesNotFoundFault() {
        ClinicReferenceNotFoundException fault = assertThrows(ClinicReferenceNotFoundException.class,
                () -> endpoint.getExamResult("CLN-9999"));

        assertEquals("CLN-9999", fault.getFaultInfo().getClinicReference());
    }
}
