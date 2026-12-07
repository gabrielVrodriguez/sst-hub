package com.ssthub.application.aso;

import com.ssthub.application.common.ConflictException;
import com.ssthub.application.common.NotFoundException;
import com.ssthub.application.company.CompanyRepository;
import com.ssthub.application.employee.EmployeeRepository;
import com.ssthub.application.exam.ExamRepository;
import com.ssthub.application.outbox.Outbox;
import com.ssthub.application.outbox.OutboxEvent;
import com.ssthub.application.outbox.OutboxEventStatus;
import com.ssthub.application.outbox.OutboxEventView;
import com.ssthub.domain.aso.Aso;
import com.ssthub.domain.company.Company;
import com.ssthub.domain.document.Cnpj;
import com.ssthub.domain.document.Cpf;
import com.ssthub.domain.employee.Employee;
import com.ssthub.domain.employee.EmployeeDetails;
import com.ssthub.domain.exam.ExamResult;
import com.ssthub.domain.exam.ExamStatus;
import com.ssthub.domain.exam.ExamType;
import com.ssthub.domain.exam.InvalidStateTransitionException;
import com.ssthub.domain.exam.OccupationalExam;
import com.ssthub.domain.exam.ProfessionalConclusion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AsoServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-03T15:00:00Z");
    private static final ExamResult RESULT = new ExamResult("SIM-0001-FIT", ProfessionalConclusion.FIT,
            Instant.parse("2026-12-03T12:00:00Z"), "PRF-SIM-0001");

    @Mock
    private AsoRepository asos;
    @Mock
    private ExamRepository exams;
    @Mock
    private EmployeeRepository employees;
    @Mock
    private CompanyRepository companies;
    @Mock
    private Outbox outbox;

    private AsoService service;

    @BeforeEach
    void setUp() {
        service = new AsoService(asos, exams, employees, companies, outbox, Clock.fixed(NOW, ZoneOffset.UTC));
        lenient().when(employees.findById(10L)).thenReturn(Optional.of(Employee.restore(10L, 1L, Cpf.parse("52998224725"),
                new EmployeeDetails("Ana Souza", LocalDate.of(1990, 5, 10), LocalDate.of(2020, 1, 6), "Soldadora", "Produção", null))));
        lenient().when(companies.findById(1L)).thenReturn(Optional.of(Company.restore(1L, Cnpj.parse("SST00000000140"), "Alfa Ltda", null)));
    }

    private void examWith(ExamStatus status, ExamResult result) {
        when(exams.findById(5L)).thenReturn(Optional.of(
                OccupationalExam.restore(5L, 10L, ExamType.PERIODIC, LocalDate.of(2026, 12, 2), status, "SIM-0001-FIT", null, 4, result)));
    }

    @Test
    @DisplayName("issuing saves the ASO first and then appends an ASO_ISSUED event referencing it")
    void issues() {
        examWith(ExamStatus.COMPLETED, RESULT);
        when(asos.save(any())).thenAnswer(call -> {
            Aso unsaved = call.getArgument(0);
            return Aso.restore(7L, unsaved.getExam(), unsaved.getWorker(), unsaved.getIssuedAt());
        });
        OutboxEventView pending = new OutboxEventView("e-1", "ASO_ISSUED", "ASO", 7L, OutboxEventStatus.PENDING, 0, null, NOW, NOW, null);
        when(outbox.latestFor("ASO", 7L)).thenReturn(Optional.of(pending));

        AsoDetails details = service.issue(5L);

        assertEquals(7L, details.getAso().getId());
        assertEquals(OutboxEventStatus.PENDING, details.getEvent().getStatus());
        InOrder order = inOrder(asos, outbox);
        order.verify(asos).save(any());
        ArgumentCaptor<OutboxEvent> event = ArgumentCaptor.forClass(OutboxEvent.class);
        order.verify(outbox).append(event.capture());
        assertEquals("ASO_ISSUED", event.getValue().getEventType());
        assertEquals("ASO", event.getValue().getAggregateType());
        assertEquals(7L, event.getValue().getAggregateId());
        assertEquals(NOW, event.getValue().getOccurredAt());
        assertEquals(4, UUID.fromString(event.getValue().getEventId()).version());
    }

    @Test
    @DisplayName("the payload carries a schema version, identifiers and the conclusion, without personal data")
    void payload() {
        examWith(ExamStatus.COMPLETED, RESULT);
        when(asos.save(any())).thenAnswer(call -> {
            Aso unsaved = call.getArgument(0);
            return Aso.restore(7L, unsaved.getExam(), unsaved.getWorker(), unsaved.getIssuedAt());
        });

        service.issue(5L);

        ArgumentCaptor<OutboxEvent> event = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outbox).append(event.capture());
        assertEquals("{schemaVersion=1, asoId=7, examId=5, employeeId=10, companyId=1, examType=PERIODIC, conclusion=FIT, "
                + "issuedAt=2026-12-03T15:00:00Z}", event.getValue().getPayload().toString());
        assertFalse(event.getValue().getPayload().toString().contains("Ana"));
    }

    @Test
    @DisplayName("an exam that is not completed is rejected: nothing saved, no event")
    void notCompleted() {
        examWith(ExamStatus.RESULT_PENDING, null);

        assertThrows(InvalidStateTransitionException.class, () -> service.issue(5L));

        verify(asos, never()).save(any());
        verify(outbox, never()).append(any());
    }

    @Test
    @DisplayName("a second issuance is a conflict on examId: nothing saved, no event")
    void duplicate() {
        examWith(ExamStatus.COMPLETED, RESULT);
        when(asos.findIdByExamId(5L)).thenReturn(Optional.of(7L));

        ConflictException error = assertThrows(ConflictException.class, () -> service.issue(5L));

        assertEquals("examId", error.getField());
        verify(asos, never()).save(any());
        verify(outbox, never()).append(any());
    }

    @Test
    @DisplayName("an unknown exam is not found")
    void unknownExam() {
        when(exams.findById(5L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.issue(5L));
        verify(outbox, never()).append(any());
    }

    @Test
    @DisplayName("a failing save never reaches the outbox (the transaction rolls back as a whole)")
    void saveFailure() {
        examWith(ExamStatus.COMPLETED, RESULT);
        when(asos.save(any())).thenThrow(new ConflictException("examId", "Este exame já tem um ASO emitido."));

        assertThrows(ConflictException.class, () -> service.issue(5L));
        verify(outbox, never()).append(any());
    }

    @Test
    @DisplayName("an unknown ASO is not found")
    void unknownAso() {
        when(asos.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.get(99L));
    }
}
