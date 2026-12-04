package com.ssthub.domain.aso;

import com.ssthub.domain.company.Company;
import com.ssthub.domain.employee.Employee;
import com.ssthub.domain.exam.ExamResult;
import com.ssthub.domain.exam.ExamStatus;
import com.ssthub.domain.exam.InvalidStateTransitionException;
import com.ssthub.domain.exam.OccupationalExam;

import java.time.Instant;
import java.util.Objects;

/**
 * ASO (Atestado de Saúde Ocupacional) issued for a completed exam.
 *
 * <p>Immutable once issued: it keeps a snapshot of the attested data, because a certificate
 * attests a situation at a point in time. The conclusion is the clinic's, never computed here.
 */
public final class Aso {

    static final String ISSUE_ACTION = "emitir o ASO de um exame";

    private final Long id;
    private final AttestedExam exam;
    private final AttestedWorker worker;
    private final Instant issuedAt;

    private Aso(Long id, AttestedExam exam, AttestedWorker worker, Instant issuedAt) {
        this.id = id;
        this.exam = Objects.requireNonNull(exam, "exam");
        this.worker = Objects.requireNonNull(worker, "worker");
        this.issuedAt = Objects.requireNonNull(issuedAt, "issuedAt");
    }

    /**
     * Issues the ASO of a completed exam with its recorded result.
     *
     * @throws InvalidStateTransitionException when the exam is not completed
     */
    public static Aso issue(OccupationalExam exam, Employee employee, Company company, Instant now) {
        ExamResult result = exam.getResult();
        if (exam.getStatus() != ExamStatus.COMPLETED || result == null) {
            throw new InvalidStateTransitionException(exam.getStatus(), ISSUE_ACTION);
        }
        if (!exam.getEmployeeId().equals(employee.getId()) || !employee.getCompanyId().equals(company.getId())) {
            throw new IllegalArgumentException("Employee and company must be the exam's");
        }
        AttestedExam attestedExam = new AttestedExam(exam.getId(), exam.getType(), exam.getScheduledDate(),
                result.getConclusion(), result.getResultAt(), result.getProfessionalId(), result.getExternalReference());
        AttestedWorker attestedWorker = new AttestedWorker(employee.getId(), employee.getFullName(), employee.getJobTitle(),
                employee.getDepartment(), company.getId(), company.getLegalName(), company.getCnpj().getValue());
        return new Aso(null, attestedExam, attestedWorker, now);
    }

    public static Aso restore(Long id, AttestedExam exam, AttestedWorker worker, Instant issuedAt) {
        return new Aso(Objects.requireNonNull(id, "id"), exam, worker, issuedAt);
    }

    /** The event announcing this ASO; requires the ASO to be saved (with an id). */
    public AsoIssued issuedEvent() {
        if (id == null) {
            throw new IllegalStateException("The ASO must be saved before announcing it");
        }
        return new AsoIssued(id, exam.getExamId(), worker.getEmployeeId(), worker.getCompanyId(),
                exam.getType(), exam.getConclusion(), issuedAt);
    }

    public Long getId() {
        return id;
    }

    public AttestedExam getExam() {
        return exam;
    }

    public AttestedWorker getWorker() {
        return worker;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }
}
