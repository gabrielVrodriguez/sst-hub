package com.ssthub.domain.exam;

import com.ssthub.domain.DomainValidationException;
import com.ssthub.domain.Violations;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * An occupational exam scheduled for an employee, with an explicit lifecycle:
 * <pre>
 *   SCHEDULED --markPerformed--> RESULT_PENDING --complete(result)--> COMPLETED
 *   SCHEDULED --reschedule-----> SCHEDULED
 *   SCHEDULED | RESULT_PENDING --cancel--> CANCELLED
 * </pre>
 * There is no status setter: each business action checks the current status and records an
 * {@link ExamStatusChange}, so the history cannot drift from the state. Time is supplied by the
 * caller ({@code today} for date rules, {@code now} for history timestamps).
 */
public class OccupationalExam {

    static final int CLINIC_REFERENCE_MAX = 30;
    static final int REASON_MIN = 3;
    static final int REASON_MAX = 500;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Long id;
    private final Long employeeId;
    private final ExamType type;
    private final int version;
    private LocalDate scheduledDate;
    private ExamStatus status;
    private String clinicReference;
    private String cancellationReason;
    private ExamResult result;
    private final List<ExamStatusChange> pendingChanges = new ArrayList<>();

    private OccupationalExam(Long id, Long employeeId, ExamType type, LocalDate scheduledDate, ExamStatus status,
                             String clinicReference, String cancellationReason, int version) {
        this.id = id;
        this.employeeId = employeeId;
        this.type = type;
        this.scheduledDate = scheduledDate;
        this.status = status;
        this.clinicReference = clinicReference;
        this.cancellationReason = cancellationReason;
        this.version = version;
    }

    /** Schedules a new exam; it starts as SCHEDULED and gets its identifier when persisted. */
    public static OccupationalExam schedule(Long employeeId, ExamType type, LocalDate scheduledDate,
                                            String clinicReference, LocalDate today, Instant now) {
        Violations violations = new Violations();
        if (employeeId == null) {
            violations.add("employeeId", "Funcionário é obrigatório.");
        }
        if (type == null) {
            violations.add("examType", "Tipo de exame é obrigatório.");
        }
        validateFutureDate(scheduledDate, today, violations);
        String reference = violations.optionalText("clinicReference", clinicReference, CLINIC_REFERENCE_MAX, "Protocolo da clínica");
        violations.throwIfAny();

        OccupationalExam exam = new OccupationalExam(null, employeeId, type, scheduledDate, ExamStatus.SCHEDULED,
                reference, null, 0);
        exam.record(null, ExamStatus.SCHEDULED, now, "Agendado para " + DATE.format(scheduledDate) + ".");
        return exam;
    }

    /** Rebuilds a persisted exam without a result (no pending history). */
    public static OccupationalExam restore(Long id, Long employeeId, ExamType type, LocalDate scheduledDate,
                                           ExamStatus status, String clinicReference, String cancellationReason,
                                           int version) {
        return restore(id, employeeId, type, scheduledDate, status, clinicReference, cancellationReason, version, null);
    }

    /** Rebuilds a persisted exam, with its clinic result when it is completed (no pending history). */
    public static OccupationalExam restore(Long id, Long employeeId, ExamType type, LocalDate scheduledDate,
                                           ExamStatus status, String clinicReference, String cancellationReason,
                                           int version, ExamResult result) {
        OccupationalExam exam = new OccupationalExam(Objects.requireNonNull(id, "id"), Objects.requireNonNull(employeeId, "employeeId"),
                Objects.requireNonNull(type, "type"), Objects.requireNonNull(scheduledDate, "scheduledDate"),
                Objects.requireNonNull(status, "status"), clinicReference, cancellationReason, version);
        exam.result = result;
        return exam;
    }

    /** The exam was performed at the clinic; its result is now awaited. */
    public void markPerformed(Instant now) {
        requireStatus("registrar a realização de um exame", ExamStatus.SCHEDULED);
        record(status, ExamStatus.RESULT_PENDING, now, "Exame realizado; aguardando resultado da clínica.");
        status = ExamStatus.RESULT_PENDING;
    }

    /** Moves a scheduled exam to another date that is not in the past. */
    public void reschedule(LocalDate newDate, LocalDate today, Instant now) {
        requireStatus("reagendar um exame", ExamStatus.SCHEDULED);
        Violations violations = new Violations();
        validateFutureDate(newDate, today, violations);
        if (violations.isEmpty() && newDate.equals(scheduledDate)) {
            violations.add("scheduledDate", "A nova data deve ser diferente da data atual.");
        }
        violations.throwIfAny();
        record(status, status, now, "Reagendado de " + DATE.format(scheduledDate) + " para " + DATE.format(newDate) + ".");
        scheduledDate = newDate;
    }

    /** Cancels an open exam; the reason is mandatory and kept with the exam and its history. */
    public void cancel(String reason, Instant now) {
        if (!status.isOpen()) {
            throw new InvalidStateTransitionException(status, "cancelar um exame");
        }
        Violations violations = new Violations();
        String validReason = violations.requireText("reason", reason, REASON_MIN, REASON_MAX, "Motivo do cancelamento");
        violations.throwIfAny();
        record(status, ExamStatus.CANCELLED, now, validReason);
        status = ExamStatus.CANCELLED;
        cancellationReason = validReason;
    }

    /**
     * Records the clinic's validated result and completes the exam. Only an exam awaiting its result
     * can be completed, and only with a result for its own clinic reference; COMPLETED is terminal,
     * so a second (possibly conflicting) result is always rejected.
     */
    public void complete(ExamResult clinicResult, Instant now) {
        requireStatus("registrar o resultado de um exame", ExamStatus.RESULT_PENDING);
        Objects.requireNonNull(clinicResult, "clinicResult");
        if (clinicReference == null || !clinicReference.equalsIgnoreCase(clinicResult.getExternalReference())) {
            throw DomainValidationException.of("clinicReference", "O resultado recebido não corresponde ao protocolo do exame.");
        }
        record(status, ExamStatus.COMPLETED, now, "Resultado recebido da clínica: " + clinicResult.getConclusion().getLabel() + ".");
        status = ExamStatus.COMPLETED;
        result = clinicResult;
    }

    /**
     * Sets or clears (blank) the clinic's protocol number while the exam is open: clinics usually
     * issue it at the visit, after the exam was registered as performed.
     */
    public void assignClinicReference(String reference) {
        if (!status.isOpen()) {
            throw new InvalidStateTransitionException(status, "alterar o protocolo da clínica de um exame");
        }
        Violations violations = new Violations();
        String validReference = violations.optionalText("clinicReference", reference, CLINIC_REFERENCE_MAX, "Protocolo da clínica");
        violations.throwIfAny();
        clinicReference = validReference;
    }

    private static void validateFutureDate(LocalDate date, LocalDate today, Violations violations) {
        Objects.requireNonNull(today, "today");
        if (date == null) {
            violations.add("scheduledDate", "Data do exame é obrigatória.");
        } else if (date.isBefore(today)) {
            violations.add("scheduledDate", "A data do exame não pode estar no passado.");
        }
    }

    private void requireStatus(String action, ExamStatus required) {
        if (status != required) {
            throw new InvalidStateTransitionException(status, action);
        }
    }

    private void record(ExamStatus from, ExamStatus to, Instant now, String note) {
        pendingChanges.add(new ExamStatusChange(from, to, Objects.requireNonNull(now, "now"), note));
    }

    /** History entries produced since this object was created or restored, to be persisted with it. */
    public List<ExamStatusChange> getPendingStatusChanges() {
        return Collections.unmodifiableList(pendingChanges);
    }

    public Long getId() {
        return id;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public ExamType getType() {
        return type;
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public ExamStatus getStatus() {
        return status;
    }

    public String getClinicReference() {
        return clinicReference;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    /** The clinic result; present only for completed exams. */
    public ExamResult getResult() {
        return result;
    }

    /** Optimistic-locking version as loaded; clients must send it back with every action. */
    public int getVersion() {
        return version;
    }

}
