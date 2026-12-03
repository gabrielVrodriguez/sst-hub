package com.ssthub.adapters.outbound.persistence;

import com.ssthub.application.common.ConcurrentModificationException;
import com.ssthub.application.common.ConflictException;
import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.application.exam.ExamSearchCriteria;
import com.ssthub.application.exam.ExamSummary;
import com.ssthub.domain.company.Company;
import com.ssthub.domain.document.Cpf;
import com.ssthub.domain.employee.Employee;
import com.ssthub.domain.employee.EmployeeDetails;
import com.ssthub.domain.exam.ExamStatus;
import com.ssthub.domain.exam.ExamStatusChange;
import com.ssthub.domain.exam.ExamType;
import com.ssthub.domain.exam.OccupationalExam;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.persistence.EntityManager;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExamRepositoryIT extends PersistenceIT {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 3);
    private static final Instant NOW = Instant.parse("2026-12-03T13:00:00.123Z");

    private Company company;
    private Employee ana;
    private Employee bruno;

    @BeforeEach
    void people() {
        company = CompanyRepositoryIT.save("Metalúrgica Exemplo Ltda", null, "11222333000181");
        ana = employee("Ana Souza", "52998224725");
        bruno = employee("Bruno Lima", "11144477735");
    }

    private Employee employee(String name, String cpf) {
        Employee employee = Employee.register(company.getId(), Cpf.parse(cpf), new EmployeeDetails(name,
                LocalDate.of(1990, 5, 10), LocalDate.of(2020, 1, 6), "Operador", "Produção", null), TODAY);
        return inTransaction(em -> new JpaEmployeeRepository(em).save(employee));
    }

    private static OccupationalExam schedule(Employee employee, ExamType type, int daysAhead, String reference) {
        OccupationalExam exam = OccupationalExam.schedule(employee.getId(), type, TODAY.plusDays(daysAhead), reference, TODAY, NOW);
        return inTransaction(em -> new JpaExamRepository(em).save(exam));
    }

    private static OccupationalExam change(Long id, java.util.function.Consumer<OccupationalExam> action) {
        return inTransaction(em -> {
            JpaExamRepository repository = new JpaExamRepository(em);
            OccupationalExam exam = repository.findById(id).orElseThrow(AssertionError::new);
            action.accept(exam);
            return repository.save(exam);
        });
    }

    @Test
    @DisplayName("saves an exam with its history and increments the version on each change")
    void saveFindAndHistory() {
        OccupationalExam exam = schedule(ana, ExamType.PERIODIC, 7, "CLN-1001");
        OccupationalExam performed = change(exam.getId(), e -> e.markPerformed(NOW.plusSeconds(60)));
        change(exam.getId(), e -> e.cancel("Funcionário desligado", NOW.plusSeconds(120)));

        List<ExamStatusChange> history = inTransaction(em -> new JpaExamRepository(em).history(exam.getId()));
        OccupationalExam reloaded = inTransaction(em -> new JpaExamRepository(em).findById(exam.getId())).orElseThrow(AssertionError::new);

        assertEquals(0, exam.getVersion());
        assertEquals(1, performed.getVersion());
        assertEquals(ExamStatus.CANCELLED, reloaded.getStatus());
        assertEquals("Funcionário desligado", reloaded.getCancellationReason());
        assertEquals(3, history.size());
        assertNull(history.get(0).getFrom());
        assertEquals(ExamStatus.SCHEDULED, history.get(0).getTo());
        assertEquals(ExamStatus.RESULT_PENDING, history.get(1).getTo());
        assertEquals(ExamStatus.CANCELLED, history.get(2).getTo());
        assertEquals(NOW, history.get(0).getChangedAt(), "instants round-trip with millisecond precision in UTC");
    }

    @Test
    @DisplayName("the database rejects a second open exam of the same type for the employee")
    void oneOpenExamPerType() {
        schedule(ana, ExamType.PERIODIC, 7, null);

        ConflictException conflict = assertThrows(ConflictException.class, () -> schedule(ana, ExamType.PERIODIC, 9, null));

        assertEquals("examType", conflict.getField());
        boolean open = inTransaction(em -> new JpaExamRepository(em).existsOpenExam(ana.getId(), ExamType.PERIODIC));
        assertTrue(open);
    }

    @Test
    @DisplayName("a cancelled exam frees the type; other types and other employees are independent")
    void openExamConstraintScope() {
        OccupationalExam first = schedule(ana, ExamType.PERIODIC, 7, null);
        change(first.getId(), e -> e.cancel("Remarcado em outra clínica", NOW));

        schedule(ana, ExamType.PERIODIC, 9, null);
        schedule(ana, ExamType.RETURN_TO_WORK, 9, null);
        schedule(bruno, ExamType.PERIODIC, 9, null);

        assertEquals(4, search(new ExamSearchCriteria(null, null, null, null)).getTotalItems());
    }

    @Test
    @DisplayName("clinic references are unique across exams")
    void clinicReferenceUnique() {
        schedule(ana, ExamType.PERIODIC, 7, "CLN-1001");

        ConflictException conflict = assertThrows(ConflictException.class, () -> schedule(bruno, ExamType.PERIODIC, 7, "CLN-1001"));

        assertEquals("clinicReference", conflict.getField());
        boolean usedByOther = inTransaction(em -> new JpaExamRepository(em).existsClinicReference("CLN-1001", null));
        assertTrue(usedByOther);
    }

    @Test
    @DisplayName("two transactions changing the same exam: the second fails as a concurrent modification")
    void optimisticLocking() {
        OccupationalExam exam = schedule(ana, ExamType.PERIODIC, 7, null);
        EntityManager first = newEntityManager();
        EntityManager second = newEntityManager();
        try {
            first.getTransaction().begin();
            second.getTransaction().begin();
            JpaExamRepository firstRepository = new JpaExamRepository(first);
            JpaExamRepository secondRepository = new JpaExamRepository(second);
            OccupationalExam seenByFirst = firstRepository.findById(exam.getId()).orElseThrow(AssertionError::new);
            OccupationalExam seenBySecond = secondRepository.findById(exam.getId()).orElseThrow(AssertionError::new);

            seenByFirst.markPerformed(NOW);
            firstRepository.save(seenByFirst);
            first.getTransaction().commit();

            seenBySecond.cancel("Cancelado em paralelo", NOW);
            assertThrows(ConcurrentModificationException.class, () -> secondRepository.save(seenBySecond));
        } finally {
            if (second.getTransaction().isActive()) {
                second.getTransaction().rollback();
            }
            first.close();
            second.close();
        }

        OccupationalExam reloaded = inTransaction(em -> new JpaExamRepository(em).findById(exam.getId())).orElseThrow(AssertionError::new);
        assertEquals(ExamStatus.RESULT_PENDING, reloaded.getStatus(), "the first change wins; the second did not overwrite it");
    }

    @Test
    @DisplayName("search filters by employee, company, status and type, newest date first, with names")
    void searchFilters() {
        OccupationalExam periodic = schedule(ana, ExamType.PERIODIC, 7, null);
        schedule(ana, ExamType.RETURN_TO_WORK, 20, null);
        schedule(bruno, ExamType.PERIODIC, 3, null);
        change(periodic.getId(), e -> e.markPerformed(NOW));

        assertEquals("RETURN_TO_WORK,PERIODIC", types(search(new ExamSearchCriteria(ana.getId(), null, null, null))));
        assertEquals("PERIODIC", types(search(new ExamSearchCriteria(null, null, ExamStatus.RESULT_PENDING, null))));
        assertEquals(2, search(new ExamSearchCriteria(null, null, null, ExamType.PERIODIC)).getTotalItems());
        assertEquals(3, search(new ExamSearchCriteria(null, company.getId(), null, null)).getTotalItems());

        ExamSummary first = search(new ExamSearchCriteria(bruno.getId(), null, null, null)).getItems().get(0);
        assertEquals("Bruno Lima", first.getEmployeeName());
        assertEquals("Metalúrgica Exemplo Ltda", first.getCompanyLegalName());
        assertFalse(search(new ExamSearchCriteria(null, null, ExamStatus.CANCELLED, null)).getTotalItems() > 0);
    }

    private static PageResult<ExamSummary> search(ExamSearchCriteria criteria) {
        return inTransaction(em -> new JpaExamRepository(em).search(criteria, new PageRequest(0, 20)));
    }

    private static String types(PageResult<ExamSummary> page) {
        return page.getItems().stream().map(item -> item.getType().name()).collect(Collectors.joining(","));
    }
}
