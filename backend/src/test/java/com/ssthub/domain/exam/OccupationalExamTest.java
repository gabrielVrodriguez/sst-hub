package com.ssthub.domain.exam;

import com.ssthub.domain.DomainValidationException;
import com.ssthub.domain.FieldViolation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OccupationalExamTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 3);
    private static final Instant NOW = Instant.parse("2026-12-03T13:00:00Z");

    private static OccupationalExam scheduled() {
        return OccupationalExam.restore(1L, 10L, ExamType.PERIODIC, TODAY.plusDays(7), ExamStatus.SCHEDULED, "CLN-1001", null, 3);
    }

    private static OccupationalExam withStatus(ExamStatus status) {
        return OccupationalExam.restore(1L, 10L, ExamType.PERIODIC, TODAY.plusDays(7), status, null, null, 3);
    }

    private static String fields(DomainValidationException error) {
        return error.getViolations().stream().map(FieldViolation::getField).collect(Collectors.joining(","));
    }

    @Nested
    class Scheduling {

        @Test
        @DisplayName("a new exam starts SCHEDULED with one history entry and no id yet")
        void schedule() {
            OccupationalExam exam = OccupationalExam.schedule(10L, ExamType.ADMISSION, TODAY.plusDays(2), " CLN-77 ", TODAY, NOW);

            assertNull(exam.getId());
            assertEquals(ExamStatus.SCHEDULED, exam.getStatus());
            assertEquals("CLN-77", exam.getClinicReference());
            List<ExamStatusChange> history = exam.getPendingStatusChanges();
            assertEquals(1, history.size());
            assertNull(history.get(0).getFrom());
            assertEquals(ExamStatus.SCHEDULED, history.get(0).getTo());
            assertEquals("Agendado para 05/12/2026.", history.get(0).getNote());
            assertEquals(NOW, history.get(0).getChangedAt());
        }

        @Test
        @DisplayName("today is a valid date; yesterday is not")
        void dateRule() {
            OccupationalExam.schedule(10L, ExamType.PERIODIC, TODAY, null, TODAY, NOW);

            DomainValidationException error = assertThrows(DomainValidationException.class,
                    () -> OccupationalExam.schedule(10L, ExamType.PERIODIC, TODAY.minusDays(1), null, TODAY, NOW));

            assertEquals("scheduledDate", fields(error));
        }

        @Test
        @DisplayName("employee, type and date are required and reported together; blank reference is absent")
        void requiredFields() {
            DomainValidationException error = assertThrows(DomainValidationException.class,
                    () -> OccupationalExam.schedule(null, null, null, "  ", TODAY, NOW));

            assertEquals("employeeId,examType,scheduledDate", fields(error));
            assertNull(OccupationalExam.schedule(10L, ExamType.PERIODIC, TODAY, "  ", TODAY, NOW).getClinicReference());
        }

        @Test
        @DisplayName("clinic reference is limited to 30 characters")
        void referenceLength() {
            String tooLong = new String(new char[31]).replace('\0', 'X');

            DomainValidationException error = assertThrows(DomainValidationException.class,
                    () -> OccupationalExam.schedule(10L, ExamType.PERIODIC, TODAY, tooLong, TODAY, NOW));

            assertEquals("clinicReference", fields(error));
        }
    }

    @Nested
    class Transitions {

        @Test
        @DisplayName("SCHEDULED -> RESULT_PENDING when the exam is performed")
        void markPerformed() {
            OccupationalExam exam = scheduled();

            exam.markPerformed(NOW);

            assertEquals(ExamStatus.RESULT_PENDING, exam.getStatus());
            ExamStatusChange change = exam.getPendingStatusChanges().get(0);
            assertEquals(ExamStatus.SCHEDULED, change.getFrom());
            assertEquals(ExamStatus.RESULT_PENDING, change.getTo());
        }

        @Test
        @DisplayName("reschedule keeps SCHEDULED, changes the date and notes both dates")
        void reschedule() {
            OccupationalExam exam = scheduled();

            exam.reschedule(TODAY.plusDays(14), TODAY, NOW);

            assertEquals(TODAY.plusDays(14), exam.getScheduledDate());
            assertEquals(ExamStatus.SCHEDULED, exam.getStatus());
            assertEquals("Reagendado de 10/12/2026 para 17/12/2026.", exam.getPendingStatusChanges().get(0).getNote());
        }

        @Test
        @DisplayName("reschedule rejects past dates and the same date")
        void rescheduleRules() {
            OccupationalExam exam = scheduled();

            assertEquals("scheduledDate", fields(assertThrows(DomainValidationException.class,
                    () -> exam.reschedule(TODAY.minusDays(1), TODAY, NOW))));
            assertEquals("scheduledDate", fields(assertThrows(DomainValidationException.class,
                    () -> exam.reschedule(TODAY.plusDays(7), TODAY, NOW))));
            assertTrue(exam.getPendingStatusChanges().isEmpty());
        }

        @Test
        @DisplayName("cancel works from SCHEDULED and RESULT_PENDING and keeps the trimmed reason")
        void cancelOpenExams() {
            for (ExamStatus open : new ExamStatus[]{ExamStatus.SCHEDULED, ExamStatus.RESULT_PENDING}) {
                OccupationalExam exam = withStatus(open);

                exam.cancel("  Funcionário desligado antes do exame  ", NOW);

                assertEquals(ExamStatus.CANCELLED, exam.getStatus());
                assertEquals("Funcionário desligado antes do exame", exam.getCancellationReason());
                assertEquals("Funcionário desligado antes do exame", exam.getPendingStatusChanges().get(0).getNote());
            }
        }

        @Test
        @DisplayName("cancel requires a reason of 3 to 500 characters")
        void cancelReason() {
            OccupationalExam exam = scheduled();

            assertEquals("reason", fields(assertThrows(DomainValidationException.class, () -> exam.cancel(" ", NOW))));
            assertEquals("reason", fields(assertThrows(DomainValidationException.class, () -> exam.cancel("ok", NOW))));
            assertEquals(ExamStatus.SCHEDULED, exam.getStatus());
        }

        @Test
        @DisplayName("clinic reference can also be set while RESULT_PENDING (clinics issue it at the visit)")
        void clinicReferenceWhileAwaitingResult() {
            OccupationalExam exam = withStatus(ExamStatus.RESULT_PENDING);

            exam.assignClinicReference("SIM-0001-FIT");

            assertEquals("SIM-0001-FIT", exam.getClinicReference());
        }

        @Test
        @DisplayName("clinic reference can be set or cleared while SCHEDULED")
        void clinicReference() {
            OccupationalExam exam = scheduled();

            exam.assignClinicReference("CLN-2002");
            assertEquals("CLN-2002", exam.getClinicReference());
            exam.assignClinicReference(" ");
            assertNull(exam.getClinicReference());
        }
    }

    @Nested
    class ForbiddenTransitions {

        @Test
        @DisplayName("RESULT_PENDING cannot be performed again or rescheduled")
        void resultPending() {
            OccupationalExam exam = withStatus(ExamStatus.RESULT_PENDING);

            assertThrows(InvalidStateTransitionException.class, () -> exam.markPerformed(NOW));
            assertThrows(InvalidStateTransitionException.class, () -> exam.reschedule(TODAY.plusDays(20), TODAY, NOW));
            assertEquals(ExamStatus.RESULT_PENDING, exam.getStatus());
        }

        @Test
        @DisplayName("terminal statuses accept no action")
        void terminalStatuses() {
            for (ExamStatus terminal : new ExamStatus[]{ExamStatus.COMPLETED, ExamStatus.CANCELLED}) {
                OccupationalExam exam = withStatus(terminal);

                assertThrows(InvalidStateTransitionException.class, () -> exam.markPerformed(NOW));
                assertThrows(InvalidStateTransitionException.class, () -> exam.reschedule(TODAY.plusDays(20), TODAY, NOW));
                assertThrows(InvalidStateTransitionException.class, () -> exam.cancel("Motivo qualquer", NOW));
                assertThrows(InvalidStateTransitionException.class, () -> exam.assignClinicReference("CLN-9"));
                assertEquals(terminal, exam.getStatus());
                assertTrue(exam.getPendingStatusChanges().isEmpty());
            }
        }

        @Test
        @DisplayName("the error message names the action and the current status in pt-BR")
        void message() {
            InvalidStateTransitionException error = assertThrows(InvalidStateTransitionException.class,
                    () -> withStatus(ExamStatus.CANCELLED).reschedule(TODAY.plusDays(20), TODAY, NOW));

            assertEquals("Não é possível reagendar um exame com status \"Cancelado\".", error.getMessage());
        }
    }

    @Nested
    class Completion {

        private OccupationalExam awaitingResult() {
            return OccupationalExam.restore(1L, 10L, ExamType.PERIODIC, TODAY, ExamStatus.RESULT_PENDING, "SIM-0001-FIT", null, 4);
        }

        private ExamResult result(String reference, ProfessionalConclusion conclusion) {
            return new ExamResult(reference, conclusion, Instant.parse("2026-12-03T12:00:00Z"), "PRF-SIM-0001");
        }

        @Test
        @DisplayName("a result for the exam's reference completes it and records the conclusion in the history")
        void complete() {
            OccupationalExam exam = awaitingResult();

            exam.complete(result("sim-0001-fit", ProfessionalConclusion.FIT), NOW);

            assertEquals(ExamStatus.COMPLETED, exam.getStatus());
            assertEquals(ProfessionalConclusion.FIT, exam.getResult().getConclusion());
            ExamStatusChange change = exam.getPendingStatusChanges().get(0);
            assertEquals(ExamStatus.RESULT_PENDING, change.getFrom());
            assertEquals(ExamStatus.COMPLETED, change.getTo());
            assertEquals("Resultado recebido da clínica: Apto.", change.getNote());
        }

        @Test
        @DisplayName("a result for another reference is rejected and the exam is unchanged")
        void referenceMismatch() {
            OccupationalExam exam = awaitingResult();

            DomainValidationException error = assertThrows(DomainValidationException.class,
                    () -> exam.complete(result("SIM-0002-FIT", ProfessionalConclusion.FIT), NOW));

            assertEquals("clinicReference", fields(error));
            assertEquals(ExamStatus.RESULT_PENDING, exam.getStatus());
            assertNull(exam.getResult());
        }

        @Test
        @DisplayName("only exams awaiting the result can be completed; a completed exam keeps its first result")
        void onlyFromResultPending() {
            OccupationalExam completed = OccupationalExam.restore(1L, 10L, ExamType.PERIODIC, TODAY, ExamStatus.COMPLETED,
                    "SIM-0001-FIT", null, 5, result("SIM-0001-FIT", ProfessionalConclusion.FIT));

            assertThrows(InvalidStateTransitionException.class,
                    () -> completed.complete(result("SIM-0001-FIT", ProfessionalConclusion.UNFIT), NOW));
            assertEquals(ProfessionalConclusion.FIT, completed.getResult().getConclusion());
            assertThrows(InvalidStateTransitionException.class,
                    () -> scheduled().complete(result("CLN-1001", ProfessionalConclusion.FIT), NOW));
            assertThrows(InvalidStateTransitionException.class, () -> completed.assignClinicReference("X"));
        }
    }
}
