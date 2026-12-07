package com.ssthub.application.exam;

import com.ssthub.application.common.ConcurrentModificationException;
import com.ssthub.application.common.ConflictException;
import com.ssthub.application.common.NotFoundException;
import com.ssthub.application.company.CompanyRepository;
import com.ssthub.application.employee.EmployeeRepository;
import com.ssthub.domain.DomainValidationException;
import com.ssthub.domain.company.Company;
import com.ssthub.domain.document.Cnpj;
import com.ssthub.domain.document.Cpf;
import com.ssthub.domain.employee.Employee;
import com.ssthub.domain.employee.EmployeeDetails;
import com.ssthub.domain.exam.ExamStatus;
import com.ssthub.domain.exam.ExamType;
import com.ssthub.domain.exam.InvalidStateTransitionException;
import com.ssthub.domain.exam.OccupationalExam;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExamServiceTest {

    /** 2026-12-03 in São Paulo. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-03T15:00:00Z"), ZoneId.of("America/Sao_Paulo"));
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 3);
    private static final Company COMPANY = Company.restore(1L, Cnpj.parse("11222333000181"), "Alfa Ltda", null);
    private static final Employee EMPLOYEE = Employee.restore(10L, 1L, Cpf.parse("52998224725"), new EmployeeDetails(
            "Ana Souza", LocalDate.of(1990, 5, 10), LocalDate.of(2020, 1, 6), "Soldadora", "Produção", null));

    @Mock
    private ExamRepository exams;
    @Mock
    private EmployeeRepository employees;
    @Mock
    private CompanyRepository companies;
    @Mock
    private ClinicRequestLog clinicRequests;

    private ExamService service() {
        return new ExamService(exams, employees, companies, clinicRequests, CLOCK);
    }

    private static OccupationalExam stored(ExamStatus status, int version) {
        return OccupationalExam.restore(5L, 10L, ExamType.PERIODIC, TODAY.plusDays(7), status, null, null, version);
    }

    private void detailsLookups() {
        lenient().when(employees.findById(10L)).thenReturn(Optional.of(EMPLOYEE));
        lenient().when(companies.findById(1L)).thenReturn(Optional.of(COMPANY));
        lenient().when(exams.history(any())).thenReturn(Collections.emptyList());
        lenient().when(clinicRequests.recent(any(), anyInt())).thenReturn(Collections.emptyList());
    }

    @Test
    @DisplayName("schedules an exam for an existing employee using today's date from the clock")
    void schedule() {
        detailsLookups();
        when(exams.existsOpenExam(10L, ExamType.PERIODIC)).thenReturn(false);
        when(exams.save(any(OccupationalExam.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ExamDetails details = service().schedule(new ScheduleExamCommand(10L, ExamType.PERIODIC, TODAY, null));

        assertEquals(ExamStatus.SCHEDULED, details.getExam().getStatus());
        assertEquals("Alfa Ltda", details.getCompany().getLegalName());
        ArgumentCaptor<OccupationalExam> saved = ArgumentCaptor.forClass(OccupationalExam.class);
        verify(exams).save(saved.capture());
        assertEquals(1, saved.getValue().getPendingStatusChanges().size());
    }

    @Test
    @DisplayName("an unknown employee is a validation error on employeeId")
    void unknownEmployee() {
        when(employees.findById(99L)).thenReturn(Optional.empty());

        DomainValidationException error = assertThrows(DomainValidationException.class,
                () -> service().schedule(new ScheduleExamCommand(99L, ExamType.PERIODIC, TODAY, null)));

        assertEquals("employeeId", error.getViolations().get(0).getField());
    }

    @Test
    @DisplayName("a second open exam of the same type is a conflict on examType")
    void openExamConflict() {
        when(employees.findById(10L)).thenReturn(Optional.of(EMPLOYEE));
        when(exams.existsOpenExam(10L, ExamType.PERIODIC)).thenReturn(true);

        ConflictException conflict = assertThrows(ConflictException.class,
                () -> service().schedule(new ScheduleExamCommand(10L, ExamType.PERIODIC, TODAY, null)));

        assertEquals("examType", conflict.getField());
        assertEquals("Este funcionário já tem um exame periódico em aberto.", conflict.getMessage());
        verify(exams, never()).save(any());
    }

    @Test
    @DisplayName("a clinic reference used by another exam is a conflict on clinicReference")
    void clinicReferenceConflict() {
        when(employees.findById(10L)).thenReturn(Optional.of(EMPLOYEE));
        when(exams.existsOpenExam(10L, ExamType.PERIODIC)).thenReturn(false);
        when(exams.existsClinicReference("CLN-1001", null)).thenReturn(true);

        ConflictException conflict = assertThrows(ConflictException.class,
                () -> service().schedule(new ScheduleExamCommand(10L, ExamType.PERIODIC, TODAY, "CLN-1001")));

        assertEquals("clinicReference", conflict.getField());
    }

    @Test
    @DisplayName("a transition with the loaded version is applied and saved")
    void transition() {
        detailsLookups();
        OccupationalExam exam = stored(ExamStatus.SCHEDULED, 2);
        when(exams.findById(5L)).thenReturn(Optional.of(exam));
        when(exams.save(exam)).thenReturn(exam);

        ExamDetails details = service().markPerformed(5L, 2);

        assertEquals(ExamStatus.RESULT_PENDING, details.getExam().getStatus());
    }

    @Test
    @DisplayName("a stale version is rejected before anything changes")
    void staleVersion() {
        OccupationalExam exam = stored(ExamStatus.SCHEDULED, 3);
        when(exams.findById(5L)).thenReturn(Optional.of(exam));

        assertThrows(ConcurrentModificationException.class, () -> service().cancel(5L, 2, "Motivo válido"));

        assertEquals(ExamStatus.SCHEDULED, exam.getStatus());
        verify(exams, never()).save(any());
    }

    @Test
    @DisplayName("an invalid transition propagates the domain error and saves nothing")
    void invalidTransition() {
        when(exams.findById(5L)).thenReturn(Optional.of(stored(ExamStatus.CANCELLED, 1)));

        assertThrows(InvalidStateTransitionException.class, () -> service().reschedule(5L, 1, TODAY.plusDays(10)));

        verify(exams, never()).save(any());
    }

    @Test
    @DisplayName("changing the clinic reference checks uniqueness excluding the exam itself")
    void clinicReferenceUpdate() {
        detailsLookups();
        OccupationalExam exam = stored(ExamStatus.SCHEDULED, 0);
        when(exams.findById(5L)).thenReturn(Optional.of(exam));
        when(exams.existsClinicReference("CLN-2002", 5L)).thenReturn(false);
        when(exams.save(exam)).thenReturn(exam);

        ExamDetails details = service().assignClinicReference(5L, 0, "CLN-2002");

        assertEquals("CLN-2002", details.getExam().getClinicReference());
    }

    @Test
    @DisplayName("an unknown exam is not found")
    void notFound() {
        when(exams.findById(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service().get(9L));
    }
}
