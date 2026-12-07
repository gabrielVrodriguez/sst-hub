package com.ssthub.adapters.inbound.rest.exam;

import com.ssthub.application.exam.ExamDetails;
import com.ssthub.domain.company.Company;
import com.ssthub.domain.document.Cnpj;
import com.ssthub.domain.document.Cpf;
import com.ssthub.domain.employee.Employee;
import com.ssthub.domain.employee.EmployeeDetails;
import com.ssthub.domain.exam.ExamStatus;
import com.ssthub.domain.exam.ExamStatusChange;
import com.ssthub.domain.exam.ExamType;
import com.ssthub.domain.exam.OccupationalExam;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ExamResponseTest {

    @Test
    @DisplayName("exam detail carries codes, version, names and the ordered history")
    void mapping() {
        OccupationalExam exam = OccupationalExam.restore(5L, 10L, ExamType.RETURN_TO_WORK, LocalDate.of(2026, 12, 10),
                ExamStatus.CANCELLED, "CLN-1001", "Motivo", 2);
        Employee employee = Employee.restore(10L, 1L, Cpf.parse("52998224725"), new EmployeeDetails("Ana Souza",
                LocalDate.of(1990, 5, 10), LocalDate.of(2020, 1, 6), "Soldadora", "Produção", null));
        Company company = Company.restore(1L, Cnpj.parse("11222333000181"), "Alfa Ltda", null);
        Instant at = Instant.parse("2026-12-03T13:00:00Z");

        ExamResponse response = ExamResponse.from(new ExamDetails(exam, employee, company, Arrays.asList(
                new ExamStatusChange(null, ExamStatus.SCHEDULED, at, "Agendado."),
                new ExamStatusChange(ExamStatus.SCHEDULED, ExamStatus.CANCELLED, at.plusSeconds(60), "Motivo")),
                java.util.Collections.<com.ssthub.application.exam.ClinicRequestEntry>emptyList()));

        assertEquals("RETURN_TO_WORK", response.getExamType());
        assertEquals("CANCELLED", response.getStatus());
        assertEquals(2, response.getVersion());
        assertEquals("Ana Souza", response.getEmployeeName());
        assertEquals("Alfa Ltda", response.getCompanyLegalName());
        assertEquals(2, response.getHistory().size());
        assertNull(response.getHistory().get(0).getFromStatus());
        assertEquals("SCHEDULED", response.getHistory().get(1).getFromStatus());
    }

    @Test
    @DisplayName("a completed exam carries its result and the clinic requests, most recent first")
    void resultAndClinicRequests() {
        com.ssthub.domain.exam.ExamResult result = new com.ssthub.domain.exam.ExamResult("SIM-0001-FIT",
                com.ssthub.domain.exam.ProfessionalConclusion.FIT, Instant.parse("2026-12-03T12:00:00Z"), "PRF-SIM-0001");
        OccupationalExam exam = OccupationalExam.restore(5L, 10L, ExamType.PERIODIC, LocalDate.of(2026, 12, 3),
                ExamStatus.COMPLETED, "SIM-0001-FIT", null, 4, result);
        Employee employee = Employee.restore(10L, 1L, Cpf.parse("52998224725"), new EmployeeDetails("Ana Souza",
                LocalDate.of(1990, 5, 10), LocalDate.of(2020, 1, 6), "Soldadora", "Produção", null));
        Company company = Company.restore(1L, Cnpj.parse("11222333000181"), "Alfa Ltda", null);

        ExamResponse response = ExamResponse.from(new ExamDetails(exam, employee, company, java.util.Collections.emptyList(),
                Arrays.asList(new com.ssthub.application.exam.ClinicRequestEntry(Instant.parse("2026-12-03T13:00:00Z"),
                        com.ssthub.application.exam.ClinicRequestOutcome.COMPLETED, 41, "Resultado recebido e registrado: Apto."))));

        assertEquals("FIT", response.getResult().getConclusion());
        assertEquals("PRF-SIM-0001", response.getResult().getProfessionalId());
        assertEquals("COMPLETED", response.getClinicRequests().get(0).getOutcome());
        assertEquals(41, response.getClinicRequests().get(0).getDurationMs());
    }
}
