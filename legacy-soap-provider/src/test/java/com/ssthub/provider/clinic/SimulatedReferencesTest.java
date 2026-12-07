package com.ssthub.provider.clinic;

import com.ssthub.provider.clinic.contract.ClinicReferenceNotFoundException;
import com.ssthub.provider.clinic.contract.ExamResult;
import com.ssthub.provider.clinic.contract.ProfessionalConclusion;
import com.ssthub.provider.clinic.contract.ResultStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulatedReferencesTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-03T14:37:42Z"), ZoneOffset.UTC);
    private final SyntheticResultCatalog catalog = new SyntheticResultCatalog(CLOCK, Duration.ofMillis(200));
    private final ClinicResultEndpoint endpoint = new ClinicResultEndpoint(catalog, CLOCK);

    @Test
    @DisplayName("SIM-<id>-FIT and -UNFIT return completed results with a synthetic professional, case-insensitively")
    void fitAndUnfit() throws ClinicReferenceNotFoundException {
        ExamResult fit = endpoint.getExamResult("sim-0007-fit");
        ExamResult unfit = endpoint.getExamResult("SIM-0007-UNFIT");

        assertEquals(ResultStatus.COMPLETED, fit.getResultStatus());
        assertEquals(ProfessionalConclusion.FIT, fit.getProfessionalConclusion());
        assertEquals("PRF-SIM-0007", fit.getProfessionalId());
        assertEquals("SIM-0007-FIT", fit.getExternalReference());
        assertEquals(Instant.parse("2026-12-03T14:37:00Z").toEpochMilli(), fit.getResultTimestamp().toGregorianCalendar().getTimeInMillis());
        assertEquals(ProfessionalConclusion.UNFIT, unfit.getProfessionalConclusion());
    }

    @Test
    @DisplayName("SIM-<id>-PENDING returns a pending result without conclusion")
    void pending() throws ClinicReferenceNotFoundException {
        ExamResult result = endpoint.getExamResult("SIM-0007-PENDING");

        assertEquals(ResultStatus.PENDING, result.getResultStatus());
        assertNull(result.getProfessionalConclusion());
    }

    @Test
    @DisplayName("SIM-<id>-INVALID returns COMPLETED without professional conclusion (deliberately malformed)")
    void invalid() throws ClinicReferenceNotFoundException {
        ExamResult result = endpoint.getExamResult("SIM-0007-INVALID");

        assertEquals(ResultStatus.COMPLETED, result.getResultStatus());
        assertNull(result.getProfessionalConclusion());
        assertNotNull(result.getProfessionalId());
    }

    @Test
    @DisplayName("SIM-<id>-SLOW answers a fit result only after the configured delay")
    void slow() throws ClinicReferenceNotFoundException {
        long start = System.nanoTime();
        ExamResult result = endpoint.getExamResult("SIM-0007-SLOW");
        long elapsedMillis = (System.nanoTime() - start) / 1_000_000;

        assertEquals(ProfessionalConclusion.FIT, result.getProfessionalConclusion());
        assertTrue(elapsedMillis >= 200, "answered after " + elapsedMillis + " ms");
    }

    @Test
    @DisplayName("unknown outcomes and malformed simulated references are not found; the fixed catalog still works")
    void unknown() throws ClinicReferenceNotFoundException {
        assertThrows(ClinicReferenceNotFoundException.class, () -> endpoint.getExamResult("SIM-0007-MAYBE"));
        assertThrows(ClinicReferenceNotFoundException.class, () -> endpoint.getExamResult("SIM--FIT"));
        assertFalse(catalog.findByReference("SIM-0007").isPresent());
        assertEquals(ProfessionalConclusion.FIT, endpoint.getExamResult("CLN-1001").getProfessionalConclusion());
    }

    @Test
    @DisplayName("the default slow delay is 5 seconds")
    void defaultDelay() {
        assertEquals(Duration.ofSeconds(5), new SyntheticResultCatalog().findByReference("SIM-1-SLOW").get().getResponseDelay());
    }
}
