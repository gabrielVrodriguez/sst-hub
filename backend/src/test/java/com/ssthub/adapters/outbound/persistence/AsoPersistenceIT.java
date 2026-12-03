package com.ssthub.adapters.outbound.persistence;

import com.ssthub.application.aso.AsoDetails;
import com.ssthub.application.aso.AsoSearchCriteria;
import com.ssthub.application.aso.AsoService;
import com.ssthub.application.common.ConflictException;
import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.application.outbox.Outbox;
import com.ssthub.application.outbox.OutboxEvent;
import com.ssthub.application.outbox.OutboxEventStatus;
import com.ssthub.application.outbox.OutboxEventView;
import com.ssthub.domain.aso.Aso;
import com.ssthub.domain.company.Company;
import com.ssthub.domain.document.Cpf;
import com.ssthub.domain.employee.Employee;
import com.ssthub.domain.employee.EmployeeDetails;
import com.ssthub.domain.exam.ExamResult;
import com.ssthub.domain.exam.ExamType;
import com.ssthub.domain.exam.OccupationalExam;
import com.ssthub.domain.exam.ProfessionalConclusion;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.persistence.EntityManager;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AsoPersistenceIT extends PersistenceIT {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 3);
    private static final Instant NOW = Instant.parse("2026-12-03T13:00:00Z");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-03T15:30:00.123Z"), ZoneOffset.UTC);

    private Company company;
    private Long fitExamId;
    private Long unfitExamId;

    @BeforeEach
    void completedExams() {
        company = CompanyRepositoryIT.save("Metalúrgica Exemplo Ltda", null, "SST00000000140");
        fitExamId = completedExam("52998224725", "Ana Souza", "SIM-0001-FIT", ProfessionalConclusion.FIT);
        unfitExamId = completedExam("39053344705", "Bia Lima", "SIM-0002-UNFIT", ProfessionalConclusion.UNFIT);
    }

    private Long completedExam(String cpf, String name, String reference, ProfessionalConclusion conclusion) {
        Employee employee = inTransaction(em -> new JpaEmployeeRepository(em).save(Employee.register(company.getId(),
                Cpf.parse(cpf), new EmployeeDetails(name, LocalDate.of(1990, 5, 10), LocalDate.of(2020, 1, 6),
                        "Soldadora", "Produção", null), TODAY)));
        Long examId = inTransaction(em -> new JpaExamRepository(em)
                .save(OccupationalExam.schedule(employee.getId(), ExamType.PERIODIC, TODAY, reference, TODAY, NOW))).getId();
        inTransaction(em -> {
            JpaExamRepository repository = new JpaExamRepository(em);
            OccupationalExam exam = repository.findById(examId).orElseThrow(AssertionError::new);
            exam.markPerformed(NOW);
            exam = repository.save(exam);
            exam.complete(new ExamResult(reference, conclusion, Instant.parse("2026-12-03T12:00:00Z"), "PRF-SIM-0001"), NOW);
            return repository.save(exam);
        });
        return examId;
    }

    private static AsoService service(EntityManager em, Outbox outbox) {
        return new AsoService(new JpaAsoRepository(em), new JpaExamRepository(em), new JpaEmployeeRepository(em),
                new JpaCompanyRepository(em), outbox, CLOCK);
    }

    private static long count(String table) {
        return inTransaction(em -> ((Number) em.createNativeQuery("select count(*) from " + table).getSingleResult()).longValue());
    }

    @Test
    @DisplayName("issuing stores the ASO snapshot and a PENDING ASO_ISSUED event in the same transaction")
    void issueRoundTrip() {
        AsoDetails issued = inTransaction(em -> service(em, new JpaOutbox(em)).issue(fitExamId));

        Aso reloaded = inTransaction(em -> new JpaAsoRepository(em).findById(issued.getAso().getId())).orElseThrow(AssertionError::new);
        assertEquals(fitExamId, reloaded.getExam().getExamId());
        assertEquals(ProfessionalConclusion.FIT, reloaded.getExam().getConclusion());
        assertEquals(Instant.parse("2026-12-03T12:00:00Z"), reloaded.getExam().getResultAt());
        assertEquals("Ana Souza", reloaded.getWorker().getName());
        assertEquals("SST00000000140", reloaded.getWorker().getCompanyCnpj());
        assertEquals(Instant.parse("2026-12-03T15:30:00.123Z"), reloaded.getIssuedAt());

        OutboxEventView event = issued.getEvent();
        assertEquals("ASO_ISSUED", event.getEventType());
        assertEquals(OutboxEventStatus.PENDING, event.getStatus());
        assertEquals(0, event.getAttempts());
        assertEquals(Optional.of(issued.getAso().getId()), inTransaction(em -> new JpaExamRepository(em).findAsoId(fitExamId)));
    }

    @Test
    @DisplayName("the payload is stored as valid JSON with identifiers and the conclusion")
    void jsonPayload() {
        AsoDetails issued = inTransaction(em -> service(em, new JpaOutbox(em)).issue(unfitExamId));

        Object[] row = inTransaction(em -> (Object[]) em.createNativeQuery("select json_valid(payload),"
                + " json_unquote(json_extract(payload, '$.conclusion')), json_extract(payload, '$.asoId'),"
                + " json_extract(payload, '$.schemaVersion'), json_unquote(json_extract(payload, '$.issuedAt')) from outbox_event")
                .getSingleResult());
        assertEquals(1, ((Number) row[0]).intValue());
        assertEquals("UNFIT", row[1]);
        assertEquals(String.valueOf(issued.getAso().getId()), String.valueOf(row[2]));
        assertEquals("1", String.valueOf(row[3]));
        assertEquals("2026-12-03T15:30:00.123Z", row[4]);
    }

    @Test
    @DisplayName("a failure while recording the event rolls back the ASO: neither row exists")
    void atomicRollback() {
        Outbox failing = new Outbox() {
            @Override
            public void append(OutboxEvent event) {
                throw new IllegalStateException("simulated outbox failure");
            }

            @Override
            public Optional<OutboxEventView> latestFor(String aggregateType, Long aggregateId) {
                return Optional.empty();
            }
        };

        assertThrows(IllegalStateException.class, () -> inTransaction(em -> service(em, failing).issue(fitExamId)));

        assertEquals(0, count("aso"));
        assertEquals(0, count("outbox_event"));
        assertFalse(inTransaction(em -> new JpaExamRepository(em).findAsoId(fitExamId)).isPresent());
    }

    @Test
    @DisplayName("a database error on the event row (value too long) also rolls back the ASO")
    void databaseFailureRollsBack() {
        assertThrows(RuntimeException.class, () -> inTransaction(em -> {
            Aso aso = service(em, new JpaOutbox(em)).issue(fitExamId).getAso();
            StringBuilder tooLong = new StringBuilder();
            for (int i = 0; i < 61; i++) {
                tooLong.append('X');
            }
            new JpaOutbox(em).append(OutboxEvent.create(tooLong.toString(), "ASO", aso.getId(), NOW,
                    java.util.Collections.<String, Object>emptyMap()));
            return null;
        }));

        assertEquals(0, count("aso"));
        assertEquals(0, count("outbox_event"));
    }

    @Test
    @DisplayName("the unique constraint rejects a second ASO for the exam, even past the pre-check")
    void oneAsoPerExam() {
        inTransaction(em -> service(em, new JpaOutbox(em)).issue(fitExamId));

        ConflictException error = assertThrows(ConflictException.class, () -> inTransaction(em -> {
            OccupationalExam exam = new JpaExamRepository(em).findById(fitExamId).orElseThrow(AssertionError::new);
            Employee employee = new JpaEmployeeRepository(em).findById(exam.getEmployeeId()).orElseThrow(AssertionError::new);
            return new JpaAsoRepository(em).save(Aso.issue(exam, employee, company, NOW));
        }));

        assertEquals("examId", error.getField());
        assertEquals(1, count("aso"));
        assertEquals(1, count("outbox_event"));
    }

    @Test
    @DisplayName("ASOs are listed newest first and filtered by conclusion and company")
    void search() {
        inTransaction(em -> service(em, new JpaOutbox(em)).issue(fitExamId));
        inTransaction(em -> service(em, new JpaOutbox(em)).issue(unfitExamId));

        PageResult<Aso> all = inTransaction(em -> new JpaAsoRepository(em).search(new AsoSearchCriteria(company.getId(), null, null),
                new PageRequest(0, 10)));
        PageResult<Aso> unfit = inTransaction(em -> new JpaAsoRepository(em).search(
                new AsoSearchCriteria(null, null, ProfessionalConclusion.UNFIT), new PageRequest(0, 10)));
        PageResult<Aso> otherCompany = inTransaction(em -> new JpaAsoRepository(em).search(
                new AsoSearchCriteria(company.getId() + 1000, null, null), new PageRequest(0, 10)));

        assertEquals(2, all.getTotalItems());
        assertTrue(all.getItems().get(0).getId() > all.getItems().get(1).getId());
        assertEquals(1, unfit.getTotalItems());
        assertEquals(unfitExamId, unfit.getItems().get(0).getExam().getExamId());
        assertEquals(0, otherCompany.getTotalItems());
    }
}
