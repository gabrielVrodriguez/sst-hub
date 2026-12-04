package com.ssthub.application.exam;

import com.ssthub.application.common.ConcurrentModificationException;
import com.ssthub.domain.DomainValidationException;
import com.ssthub.domain.exam.ExamResult;
import com.ssthub.domain.exam.ExamStatus;
import com.ssthub.domain.exam.ExamType;
import com.ssthub.domain.exam.InvalidStateTransitionException;
import com.ssthub.domain.exam.OccupationalExam;
import com.ssthub.domain.exam.ProfessionalConclusion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExamResultServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-03T15:00:00Z"), ZoneOffset.UTC);
    private static final ExamResult FIT = new ExamResult("SIM-0001-FIT", ProfessionalConclusion.FIT,
            Instant.parse("2026-12-03T14:00:00Z"), "PRF-SIM-0001");

    @Mock
    private ExamService exams;
    @Mock
    private ClinicResultGateway clinic;
    @Mock
    private ClinicRequestRecorder recorder;

    private ExamResultService service() {
        return new ExamResultService(exams, clinic, recorder, CLOCK);
    }

    private static ExamDetails details(ExamStatus status, String reference, int version) {
        OccupationalExam exam = OccupationalExam.restore(5L, 10L, ExamType.PERIODIC, LocalDate.of(2026, 12, 1),
                status, reference, null, version);
        return new ExamDetails(exam, null, null, Collections.emptyList(), Collections.emptyList());
    }

    private ClinicRequestEntry loggedEntry() {
        ArgumentCaptor<ClinicRequestEntry> entry = ArgumentCaptor.forClass(ClinicRequestEntry.class);
        verify(recorder).record(eq(5L), entry.capture());
        return entry.getValue();
    }

    @Test
    @DisplayName("a completed clinic answer is recorded with the loaded version and logged as COMPLETED")
    void completed() {
        when(exams.get(5L)).thenReturn(details(ExamStatus.RESULT_PENDING, "SIM-0001-FIT", 3));
        when(clinic.fetchResult("SIM-0001-FIT")).thenReturn(ClinicResultLookup.completed(FIT));

        ResultRequestOutcome outcome = service().requestResult(5L, 3);

        assertEquals(ClinicRequestOutcome.COMPLETED, outcome.getOutcome());
        verify(exams).recordResult(5L, 3, FIT);
        ClinicRequestEntry entry = loggedEntry();
        assertEquals(ClinicRequestOutcome.COMPLETED, entry.getOutcome());
        assertEquals(CLOCK.instant(), entry.getRequestedAt());
        assertEquals("Resultado recebido e registrado: Apto.", entry.getSummary());
    }

    @Test
    @DisplayName("a pending answer leaves the exam untouched and is logged as PENDING")
    void pending() {
        when(exams.get(5L)).thenReturn(details(ExamStatus.RESULT_PENDING, "SIM-0001-PENDING", 3));
        when(clinic.fetchResult("SIM-0001-PENDING")).thenReturn(ClinicResultLookup.pending());

        ResultRequestOutcome outcome = service().requestResult(5L, 3);

        assertEquals(ClinicRequestOutcome.PENDING, outcome.getOutcome());
        verify(exams, never()).recordResult(anyLong(), anyInt(), any());
        assertEquals(ClinicRequestOutcome.PENDING, loggedEntry().getOutcome());
    }

    @Test
    @DisplayName("an unavailable clinic is logged (with the technical cause) and rethrown; nothing is recorded")
    void unavailable() {
        when(exams.get(5L)).thenReturn(details(ExamStatus.RESULT_PENDING, "SIM-0001-SLOW", 3));
        when(clinic.fetchResult(anyString())).thenThrow(new ClinicUnavailableException("SocketTimeoutException"));

        assertThrows(ClinicUnavailableException.class, () -> service().requestResult(5L, 3));

        verify(exams, never()).recordResult(anyLong(), anyInt(), any());
        ClinicRequestEntry entry = loggedEntry();
        assertEquals(ClinicRequestOutcome.UNAVAILABLE, entry.getOutcome());
        assertTrue(entry.getSummary().contains("SocketTimeoutException"));
    }

    @Test
    @DisplayName("invalid answers and unknown references are logged with their outcome and rethrown")
    void invalidAndNotFound() {
        when(exams.get(5L)).thenReturn(details(ExamStatus.RESULT_PENDING, "SIM-0001-INVALID", 3));
        when(clinic.fetchResult(anyString())).thenThrow(new ClinicInvalidResponseException("COMPLETED without professional conclusion"));

        assertThrows(ClinicInvalidResponseException.class, () -> service().requestResult(5L, 3));
        assertEquals(ClinicRequestOutcome.INVALID_RESPONSE, loggedEntry().getOutcome());
    }

    @Test
    @DisplayName("if recording fails (exam changed during the call) the request is still logged and the error rethrown")
    void recordingFails() {
        when(exams.get(5L)).thenReturn(details(ExamStatus.RESULT_PENDING, "SIM-0001-FIT", 3));
        when(clinic.fetchResult("SIM-0001-FIT")).thenReturn(ClinicResultLookup.completed(FIT));
        when(exams.recordResult(5L, 3, FIT)).thenThrow(new ConcurrentModificationException("alterado"));

        assertThrows(ConcurrentModificationException.class, () -> service().requestResult(5L, 3));

        ClinicRequestEntry entry = loggedEntry();
        assertEquals(ClinicRequestOutcome.COMPLETED, entry.getOutcome());
        assertTrue(entry.getSummary().startsWith("Resultado recebido, mas não registrado"));
    }

    @Test
    @DisplayName("preconditions fail before contacting the clinic: stale version, wrong status, missing reference")
    void preconditions() {
        when(exams.get(5L)).thenReturn(details(ExamStatus.RESULT_PENDING, "SIM-0001-FIT", 4));
        assertThrows(ConcurrentModificationException.class, () -> service().requestResult(5L, 3));

        when(exams.get(5L)).thenReturn(details(ExamStatus.SCHEDULED, "SIM-0001-FIT", 3));
        assertThrows(InvalidStateTransitionException.class, () -> service().requestResult(5L, 3));

        when(exams.get(5L)).thenReturn(details(ExamStatus.RESULT_PENDING, null, 3));
        DomainValidationException error = assertThrows(DomainValidationException.class, () -> service().requestResult(5L, 3));
        assertEquals("clinicReference", error.getViolations().get(0).getField());

        verifyNoInteractions(clinic, recorder);
    }
}
