package com.ssthub.application.aso;

import com.ssthub.application.common.ConflictException;
import com.ssthub.application.common.NotFoundException;
import com.ssthub.application.common.PageRequest;
import com.ssthub.application.common.PageResult;
import com.ssthub.application.company.CompanyRepository;
import com.ssthub.application.employee.EmployeeRepository;
import com.ssthub.application.exam.ExamRepository;
import com.ssthub.application.exam.ExamService;
import com.ssthub.application.outbox.Outbox;
import com.ssthub.application.outbox.OutboxEvent;
import com.ssthub.domain.aso.Aso;
import com.ssthub.domain.aso.AsoIssued;
import com.ssthub.domain.company.Company;
import com.ssthub.domain.employee.Employee;
import com.ssthub.domain.exam.OccupationalExam;

import javax.enterprise.context.ApplicationScoped;
import javax.inject.Inject;
import javax.transaction.Transactional;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * ASO use cases. Issuance saves the ASO and appends its {@code ASO_ISSUED} event in one JTA
 * transaction (Transactional Outbox, ADR-003): both are committed, or neither is.
 */
@ApplicationScoped
@Transactional
public class AsoService {

    public static final String RESOURCE = "ASO";
    public static final String AGGREGATE_TYPE = "ASO";
    static final int PAYLOAD_SCHEMA_VERSION = 1;
    static final String DUPLICATE_MESSAGE = "Este exame já tem um ASO emitido.";

    private AsoRepository asos;
    private ExamRepository exams;
    private EmployeeRepository employees;
    private CompanyRepository companies;
    private Outbox outbox;
    private Clock clock;

    /** Required by CDI to create the client proxy. */
    protected AsoService() {
    }

    @Inject
    public AsoService(AsoRepository asos, ExamRepository exams, EmployeeRepository employees, CompanyRepository companies,
                      Outbox outbox, Clock clock) {
        this.asos = asos;
        this.exams = exams;
        this.employees = employees;
        this.companies = companies;
        this.outbox = outbox;
        this.clock = clock;
    }

    /**
     * Issues the ASO of a completed exam and records its integration event atomically.
     *
     * @throws NotFoundException when the exam does not exist
     * @throws com.ssthub.domain.exam.InvalidStateTransitionException when the exam is not completed
     * @throws ConflictException when the exam already has an ASO (pre-check; the unique constraint covers races)
     */
    public AsoDetails issue(Long examId) {
        OccupationalExam exam = exams.findById(examId)
                .orElseThrow(() -> new NotFoundException(ExamService.RESOURCE, "Exame não encontrado."));
        Employee employee = employees.findById(exam.getEmployeeId())
                .orElseThrow(() -> new IllegalStateException("Employee missing for exam " + examId));
        Company company = companies.findById(employee.getCompanyId())
                .orElseThrow(() -> new IllegalStateException("Company missing for employee " + employee.getId()));

        Aso candidate = Aso.issue(exam, employee, company, clock.instant());
        if (asos.findIdByExamId(examId).isPresent()) {
            throw new ConflictException("examId", DUPLICATE_MESSAGE);
        }
        Aso aso = asos.save(candidate);
        outbox.append(eventFor(aso.issuedEvent()));
        return details(aso);
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public AsoDetails get(Long id) {
        return details(asos.findById(id).orElseThrow(() -> new NotFoundException(RESOURCE, "ASO não encontrado.")));
    }

    @Transactional(Transactional.TxType.SUPPORTS)
    public PageResult<Aso> search(AsoSearchCriteria criteria, PageRequest pageRequest) {
        return asos.search(criteria, pageRequest);
    }

    /** Payload: identifiers and the conclusion only (no names or document numbers). */
    static OutboxEvent eventFor(AsoIssued issued) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("schemaVersion", PAYLOAD_SCHEMA_VERSION);
        payload.put("asoId", issued.getAsoId());
        payload.put("examId", issued.getExamId());
        payload.put("employeeId", issued.getEmployeeId());
        payload.put("companyId", issued.getCompanyId());
        payload.put("examType", issued.getExamType().name());
        payload.put("conclusion", issued.getConclusion().name());
        payload.put("issuedAt", issued.getIssuedAt().toString());
        return OutboxEvent.create(AsoIssued.TYPE, AGGREGATE_TYPE, issued.getAsoId(), issued.getIssuedAt(), payload);
    }

    private AsoDetails details(Aso aso) {
        return new AsoDetails(aso, outbox.latestFor(AGGREGATE_TYPE, aso.getId()).orElse(null));
    }
}
