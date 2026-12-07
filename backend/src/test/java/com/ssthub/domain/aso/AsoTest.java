package com.ssthub.domain.aso;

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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AsoTest {

    private static final Instant NOW = Instant.parse("2026-12-03T15:00:00Z");
    private static final ExamResult RESULT = new ExamResult("SIM-0001-UNFIT", ProfessionalConclusion.UNFIT,
            Instant.parse("2026-12-03T12:00:00Z"), "PRF-SIM-0001");
    private static final Employee EMPLOYEE = Employee.restore(10L, 1L, Cpf.parse("52998224725"),
            new EmployeeDetails("Ana Souza", LocalDate.of(1990, 5, 10), LocalDate.of(2020, 1, 6), "Soldadora", "Produção", null));
    private static final Company COMPANY = Company.restore(1L, Cnpj.parse("SST00000000140"), "Alfa Ltda", null);

    private static OccupationalExam exam(ExamStatus status, ExamResult result) {
        return OccupationalExam.restore(5L, 10L, ExamType.PERIODIC, LocalDate.of(2026, 12, 2), status, "SIM-0001-UNFIT", null, 4, result);
    }

    @Test
    @DisplayName("a completed exam yields an ASO with the clinic's conclusion and a snapshot of the attested data")
    void issuesForCompletedExam() {
        Aso aso = Aso.issue(exam(ExamStatus.COMPLETED, RESULT), EMPLOYEE, COMPANY, NOW);

        assertNull(aso.getId());
        assertEquals(NOW, aso.getIssuedAt());
        assertEquals(5L, aso.getExam().getExamId());
        assertEquals(ExamType.PERIODIC, aso.getExam().getType());
        assertEquals(LocalDate.of(2026, 12, 2), aso.getExam().getDate());
        assertEquals(ProfessionalConclusion.UNFIT, aso.getExam().getConclusion());
        assertEquals(RESULT.getResultAt(), aso.getExam().getResultAt());
        assertEquals("PRF-SIM-0001", aso.getExam().getProfessionalId());
        assertEquals("SIM-0001-UNFIT", aso.getExam().getClinicReference());
        assertEquals("Ana Souza", aso.getWorker().getName());
        assertEquals("Soldadora", aso.getWorker().getJobTitle());
        assertEquals("Produção", aso.getWorker().getDepartment());
        assertEquals("Alfa Ltda", aso.getWorker().getCompanyLegalName());
        assertEquals("SST00000000140", aso.getWorker().getCompanyCnpj());
    }

    @ParameterizedTest
    @EnumSource(value = ExamStatus.class, names = {"SCHEDULED", "RESULT_PENDING", "CANCELLED"})
    @DisplayName("exams that are not completed cannot receive an ASO")
    void rejectsOpenOrCancelledExams(ExamStatus status) {
        InvalidStateTransitionException error = assertThrows(InvalidStateTransitionException.class,
                () -> Aso.issue(exam(status, null), EMPLOYEE, COMPANY, NOW));

        assertEquals(status, error.getCurrentStatus());
        assertTrue(error.getMessage().startsWith("Não é possível emitir o ASO de um exame com status"), error.getMessage());
    }

    @Test
    @DisplayName("the employee and company must be the exam's")
    void rejectsForeignEmployee() {
        Employee other = Employee.restore(11L, 1L, Cpf.parse("39053344705"), new EmployeeDetails("Bia Lima",
                LocalDate.of(1991, 1, 1), LocalDate.of(2021, 1, 4), "Técnica", "Qualidade", null));

        assertThrows(IllegalArgumentException.class, () -> Aso.issue(exam(ExamStatus.COMPLETED, RESULT), other, COMPANY, NOW));
    }

    @Test
    @DisplayName("the issued event needs the saved id and carries identifiers and the conclusion")
    void issuedEvent() {
        Aso unsaved = Aso.issue(exam(ExamStatus.COMPLETED, RESULT), EMPLOYEE, COMPANY, NOW);
        assertThrows(IllegalStateException.class, unsaved::issuedEvent);

        AsoIssued event = Aso.restore(7L, unsaved.getExam(), unsaved.getWorker(), NOW).issuedEvent();

        assertEquals(7L, event.getAsoId());
        assertEquals(5L, event.getExamId());
        assertEquals(10L, event.getEmployeeId());
        assertEquals(1L, event.getCompanyId());
        assertEquals(ExamType.PERIODIC, event.getExamType());
        assertEquals(ProfessionalConclusion.UNFIT, event.getConclusion());
        assertEquals(NOW, event.getIssuedAt());
    }
}
