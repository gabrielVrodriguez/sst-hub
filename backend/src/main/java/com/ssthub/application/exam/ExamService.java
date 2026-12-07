package com.ssthub.application.exam;

import com.ssthub.application.common.ConcurrentModificationException;
import com.ssthub.application.common.ConflictException;
import com.ssthub.application.common.NotFoundException;
import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.application.company.CompanyRepository;
import com.ssthub.application.employee.EmployeeRepository;
import com.ssthub.domain.DomainValidationException;
import com.ssthub.domain.company.Company;
import com.ssthub.domain.employee.Employee;
import com.ssthub.domain.exam.ExamResult;
import com.ssthub.domain.exam.OccupationalExam;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.transaction.Transactional;
import java.time.Clock;
import java.time.LocalDate;
import java.util.function.Consumer;

/**
 * Exam use cases. Each transition receives the version the client loaded: a mismatch means the
 * client acted on a stale screen and is rejected before anything changes (the JPA {@code @Version}
 * additionally catches races between transactions that read the same version).
 */
@ApplicationScoped
@Transactional
public class ExamService {

    public static final String RESOURCE = "Exame";
    static final int RECENT_CLINIC_REQUESTS = 10;
    static final String STALE_MESSAGE = "O exame foi alterado por outra operação. Recarregue a página e tente novamente.";

    private ExamRepository exams;
    private EmployeeRepository employees;
    private CompanyRepository companies;
    private ClinicRequestLog clinicRequests;
    private Clock clock;

    /** Required by CDI to create the client proxy. */
    protected ExamService() {
    }

    @Inject
    public ExamService(ExamRepository exams, EmployeeRepository employees, CompanyRepository companies,
                       ClinicRequestLog clinicRequests, Clock clock) {
        this.exams = exams;
        this.employees = employees;
        this.companies = companies;
        this.clinicRequests = clinicRequests;
        this.clock = clock;
    }

    public ExamDetails schedule(ScheduleExamCommand command) {
        Employee employee = command.getEmployeeId() == null ? null
                : employees.findById(command.getEmployeeId())
                        .orElseThrow(() -> DomainValidationException.of("employeeId", "Funcionário não encontrado."));
        OccupationalExam exam = OccupationalExam.schedule(command.getEmployeeId(), command.getType(),
                command.getScheduledDate(), command.getClinicReference(), today(), clock.instant());

        if (exams.existsOpenExam(exam.getEmployeeId(), exam.getType())) {
            throw new ConflictException("examType", "Este funcionário já tem um exame "
                    + exam.getType().getLabel().toLowerCase() + " em aberto.");
        }
        ensureClinicReferenceAvailable(exam.getClinicReference(), null);
        return details(exams.save(exam), employee);
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public ExamDetails get(Long id) {
        return details(find(id), null);
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public PageResult<ExamSummary> search(ExamSearchCriteria criteria, PageRequest pageRequest) {
        return exams.search(criteria, pageRequest);
    }

    public ExamDetails markPerformed(Long id, int expectedVersion) {
        return change(id, expectedVersion, exam -> exam.markPerformed(clock.instant()));
    }

    public ExamDetails reschedule(Long id, int expectedVersion, LocalDate newDate) {
        return change(id, expectedVersion, exam -> exam.reschedule(newDate, today(), clock.instant()));
    }

    public ExamDetails cancel(Long id, int expectedVersion, String reason) {
        return change(id, expectedVersion, exam -> exam.cancel(reason, clock.instant()));
    }

    public ExamDetails assignClinicReference(Long id, int expectedVersion, String clinicReference) {
        return change(id, expectedVersion, exam -> {
            exam.assignClinicReference(clinicReference);
            ensureClinicReferenceAvailable(exam.getClinicReference(), exam.getId());
        });
    }

    /**
     * Records a validated clinic result and completes the exam, in its own transaction, re-checking
     * the version the client loaded before the (non-transactional) clinic call.
     */
    public ExamDetails recordResult(Long id, int expectedVersion, ExamResult result) {
        return change(id, expectedVersion, exam -> exam.complete(result, clock.instant()));
    }

    private ExamDetails change(Long id, int expectedVersion, Consumer<OccupationalExam> action) {
        OccupationalExam exam = find(id);
        if (exam.getVersion() != expectedVersion) {
            throw new ConcurrentModificationException(STALE_MESSAGE);
        }
        action.accept(exam);
        return details(exams.save(exam), null);
    }

    private void ensureClinicReferenceAvailable(String reference, Long excludedExamId) {
        if (reference != null && exams.existsClinicReference(reference, excludedExamId)) {
            throw new ConflictException("clinicReference", "Este protocolo da clínica já está em uso em outro exame.");
        }
    }

    private OccupationalExam find(Long id) {
        return exams.findById(id).orElseThrow(() -> new NotFoundException(RESOURCE, "Exame não encontrado."));
    }

    private ExamDetails details(OccupationalExam exam, Employee knownEmployee) {
        Employee employee = knownEmployee != null ? knownEmployee : employees.findById(exam.getEmployeeId())
                .orElseThrow(() -> new IllegalStateException("Employee missing for exam " + exam.getId()));
        Company company = companies.findById(employee.getCompanyId())
                .orElseThrow(() -> new IllegalStateException("Company missing for employee " + employee.getId()));
        return new ExamDetails(exam, employee, company, exams.history(exam.getId()),
                clinicRequests.recent(exam.getId(), RECENT_CLINIC_REQUESTS), exams.findAsoId(exam.getId()).orElse(null));
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
