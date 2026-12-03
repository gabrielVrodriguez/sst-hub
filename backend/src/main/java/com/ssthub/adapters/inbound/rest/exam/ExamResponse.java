package com.ssthub.adapters.inbound.rest.exam;

import com.ssthub.application.exam.ClinicRequestEntry;
import com.ssthub.application.exam.ExamDetails;
import com.ssthub.domain.exam.ExamResult;
import com.ssthub.domain.exam.ExamStatusChange;
import com.ssthub.domain.exam.OccupationalExam;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Exam detail with its history (oldest first) and the version clients must send back with actions. */
public class ExamResponse {

    private Long id;
    private int version;
    private Long employeeId;
    private String employeeName;
    private Long companyId;
    private String companyLegalName;
    private String examType;
    private LocalDate scheduledDate;
    private String status;
    private String clinicReference;
    private String cancellationReason;
    private Result result;
    private Long asoId;
    private List<HistoryEntry> history = new ArrayList<>();
    private List<ClinicRequest> clinicRequests = new ArrayList<>();

    public static ExamResponse from(ExamDetails details) {
        OccupationalExam exam = details.getExam();
        ExamResponse response = new ExamResponse();
        response.id = exam.getId();
        response.version = exam.getVersion();
        response.employeeId = exam.getEmployeeId();
        response.employeeName = details.getEmployee().getFullName();
        response.companyId = details.getCompany().getId();
        response.companyLegalName = details.getCompany().getLegalName();
        response.examType = exam.getType().name();
        response.scheduledDate = exam.getScheduledDate();
        response.status = exam.getStatus().name();
        response.clinicReference = exam.getClinicReference();
        response.cancellationReason = exam.getCancellationReason();
        for (ExamStatusChange change : details.getHistory()) {
            response.history.add(new HistoryEntry(change));
        }
        response.asoId = details.getAsoId();
        if (exam.getResult() != null) {
            response.result = new Result(exam.getResult());
        }
        for (ClinicRequestEntry entry : details.getClinicRequests()) {
            response.clinicRequests.add(new ClinicRequest(entry));
        }
        return response;
    }

    public Long getId() {
        return id;
    }

    public int getVersion() {
        return version;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public String getCompanyLegalName() {
        return companyLegalName;
    }

    public String getExamType() {
        return examType;
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public String getStatus() {
        return status;
    }

    public String getClinicReference() {
        return clinicReference;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public List<HistoryEntry> getHistory() {
        return history;
    }

    /** The exam's ASO, once issued. */
    public Long getAsoId() {
        return asoId;
    }

    /** Present only for completed exams. */
    public Result getResult() {
        return result;
    }

    /** Most recent clinic requests first. */
    public List<ClinicRequest> getClinicRequests() {
        return clinicRequests;
    }

    /** The clinic result as received (the system never infers the conclusion). */
    public static class Result {

        private final String conclusion;
        private final Instant resultAt;
        private final String professionalId;
        private final String externalReference;

        Result(ExamResult result) {
            this.conclusion = result.getConclusion().name();
            this.resultAt = result.getResultAt();
            this.professionalId = result.getProfessionalId();
            this.externalReference = result.getExternalReference();
        }

        public String getConclusion() {
            return conclusion;
        }

        public Instant getResultAt() {
            return resultAt;
        }

        public String getProfessionalId() {
            return professionalId;
        }

        public String getExternalReference() {
            return externalReference;
        }
    }

    /** One logged request to the clinic. */
    public static class ClinicRequest {

        private final Instant requestedAt;
        private final String outcome;
        private final long durationMs;
        private final String summary;

        ClinicRequest(ClinicRequestEntry entry) {
            this.requestedAt = entry.getRequestedAt();
            this.outcome = entry.getOutcome().name();
            this.durationMs = entry.getDurationMillis();
            this.summary = entry.getSummary();
        }

        public Instant getRequestedAt() {
            return requestedAt;
        }

        public String getOutcome() {
            return outcome;
        }

        public long getDurationMs() {
            return durationMs;
        }

        public String getSummary() {
            return summary;
        }
    }

    /** One status change; {@code changedAt} is an ISO-8601 UTC instant. */
    public static class HistoryEntry {

        private final String fromStatus;
        private final String toStatus;
        private final Instant changedAt;
        private final String note;

        HistoryEntry(ExamStatusChange change) {
            this.fromStatus = change.getFrom() == null ? null : change.getFrom().name();
            this.toStatus = change.getTo().name();
            this.changedAt = change.getChangedAt();
            this.note = change.getNote();
        }

        public String getFromStatus() {
            return fromStatus;
        }

        public String getToStatus() {
            return toStatus;
        }

        public Instant getChangedAt() {
            return changedAt;
        }

        public String getNote() {
            return note;
        }
    }
}
