package com.ssthub.adapters.outbound.persistence;

import com.ssthub.application.exam.ClinicRequestEntry;
import com.ssthub.application.exam.ClinicRequestOutcome;
import com.ssthub.domain.company.Company;
import com.ssthub.domain.document.Cpf;
import com.ssthub.domain.employee.Employee;
import com.ssthub.domain.employee.EmployeeDetails;
import com.ssthub.domain.exam.ExamResult;
import com.ssthub.domain.exam.ExamStatus;
import com.ssthub.domain.exam.ExamType;
import com.ssthub.domain.exam.OccupationalExam;
import com.ssthub.domain.exam.ProfessionalConclusion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ClinicResultPersistenceIT extends PersistenceIT {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 3);
    private static final Instant NOW = Instant.parse("2026-12-03T13:00:00Z");

    private Long examId;

    @BeforeEach
    void examAwaitingResult() {
        Company company = CompanyRepositoryIT.save("Metalúrgica Exemplo Ltda", null, "11222333000181");
        Employee employee = inTransaction(em -> new JpaEmployeeRepository(em).save(Employee.register(company.getId(),
                Cpf.parse("52998224725"), new EmployeeDetails("Ana Souza", LocalDate.of(1990, 5, 10),
                        LocalDate.of(2020, 1, 6), "Operadora", "Produção", null), TODAY)));
        OccupationalExam exam = OccupationalExam.schedule(employee.getId(), ExamType.PERIODIC, TODAY, "SIM-0001-FIT", TODAY, NOW);
        OccupationalExam saved = inTransaction(em -> new JpaExamRepository(em).save(exam));
        examId = saved.getId();
        inTransaction(em -> {
            JpaExamRepository repository = new JpaExamRepository(em);
            OccupationalExam loaded = repository.findById(examId).orElseThrow(AssertionError::new);
            loaded.markPerformed(NOW);
            return repository.save(loaded);
        });
    }

    @Test
    @DisplayName("a completed exam is stored with its result and restored with it")
    void resultRoundTrip() {
        inTransaction(em -> {
            JpaExamRepository repository = new JpaExamRepository(em);
            OccupationalExam exam = repository.findById(examId).orElseThrow(AssertionError::new);
            assertNull(exam.getResult());
            exam.complete(new ExamResult("SIM-0001-FIT", ProfessionalConclusion.UNFIT,
                    Instant.parse("2026-12-03T12:34:56.789Z"), "PRF-SIM-0001"), NOW);
            return repository.save(exam);
        });

        OccupationalExam reloaded = inTransaction(em -> new JpaExamRepository(em).findById(examId)).orElseThrow(AssertionError::new);

        assertEquals(ExamStatus.COMPLETED, reloaded.getStatus());
        assertEquals(ProfessionalConclusion.UNFIT, reloaded.getResult().getConclusion());
        assertEquals(Instant.parse("2026-12-03T12:34:56.789Z"), reloaded.getResult().getResultAt());
        assertEquals("PRF-SIM-0001", reloaded.getResult().getProfessionalId());
    }

    @Test
    @DisplayName("clinic requests are logged and listed most recent first, limited")
    void requestLog() {
        inTransaction(em -> {
            JpaClinicRequestLog log = new JpaClinicRequestLog(em);
            log.record(examId, new ClinicRequestEntry(NOW, ClinicRequestOutcome.UNAVAILABLE, 2004, "Clínica indisponível (SocketTimeoutException)."));
            log.record(examId, new ClinicRequestEntry(NOW.plusSeconds(60), ClinicRequestOutcome.PENDING, 35, "Resultado ainda não liberado."));
            log.record(examId, new ClinicRequestEntry(NOW.plusSeconds(120), ClinicRequestOutcome.COMPLETED, 41, "Resultado recebido e registrado: Apto."));
            return null;
        });

        List<ClinicRequestEntry> recent = inTransaction(em -> new JpaClinicRequestLog(em).recent(examId, 2));

        assertEquals(2, recent.size());
        assertEquals(ClinicRequestOutcome.COMPLETED, recent.get(0).getOutcome());
        assertEquals(ClinicRequestOutcome.PENDING, recent.get(1).getOutcome());
        assertEquals(41, recent.get(0).getDurationMillis());
    }
}
