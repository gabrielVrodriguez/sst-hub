package com.ssthub.adapters.inbound.rest.aso;

import com.ssthub.application.aso.AsoDetails;
import com.ssthub.application.outbox.OutboxEventView;
import com.ssthub.domain.aso.Aso;
import com.ssthub.domain.aso.AttestedExam;
import com.ssthub.domain.aso.AttestedWorker;
import com.ssthub.domain.document.Cnpj;

import java.time.Instant;
import java.time.LocalDate;

/** An issued ASO: the attested snapshot, references and the state of its integration event. */
public class AsoResponse {

    private Long id;
    private Long examId;
    private Long employeeId;
    private Long companyId;
    private String employeeName;
    private String jobTitle;
    private String department;
    private String companyLegalName;
    private String companyCnpj;
    private String examType;
    private LocalDate examDate;
    private String conclusion;
    private Instant resultAt;
    private String professionalId;
    private String clinicReference;
    private Instant issuedAt;
    private Event event;

    public static AsoResponse from(AsoDetails details) {
        Aso aso = details.getAso();
        AttestedExam exam = aso.getExam();
        AttestedWorker worker = aso.getWorker();
        AsoResponse response = new AsoResponse();
        response.id = aso.getId();
        response.examId = exam.getExamId();
        response.employeeId = worker.getEmployeeId();
        response.companyId = worker.getCompanyId();
        response.employeeName = worker.getName();
        response.jobTitle = worker.getJobTitle();
        response.department = worker.getDepartment();
        response.companyLegalName = worker.getCompanyLegalName();
        response.companyCnpj = Cnpj.parse(worker.getCompanyCnpj()).format();
        response.examType = exam.getType().name();
        response.examDate = exam.getDate();
        response.conclusion = exam.getConclusion().name();
        response.resultAt = exam.getResultAt();
        response.professionalId = exam.getProfessionalId();
        response.clinicReference = exam.getClinicReference();
        response.issuedAt = aso.getIssuedAt();
        response.event = details.getEvent() == null ? null : new Event(details.getEvent());
        return response;
    }

    public Long getId() {
        return id;
    }

    public Long getExamId() {
        return examId;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public String getDepartment() {
        return department;
    }

    public String getCompanyLegalName() {
        return companyLegalName;
    }

    /** Formatted CNPJ (attested at issuance). */
    public String getCompanyCnpj() {
        return companyCnpj;
    }

    public String getExamType() {
        return examType;
    }

    public LocalDate getExamDate() {
        return examDate;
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

    public String getClinicReference() {
        return clinicReference;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }

    public Event getEvent() {
        return event;
    }

    /** Delivery state of the ASO_ISSUED integration event. */
    public static class Event {

        private final String eventId;
        private final String eventType;
        private final String status;
        private final int attempts;
        private final String lastError;
        private final Instant createdAt;
        private final Instant nextAttemptAt;
        private final Instant processedAt;

        Event(OutboxEventView view) {
            this.eventId = view.getEventId();
            this.eventType = view.getEventType();
            this.status = view.getStatus().name();
            this.attempts = view.getAttempts();
            this.lastError = view.getLastError();
            this.createdAt = view.getCreatedAt();
            this.nextAttemptAt = view.getNextAttemptAt();
            this.processedAt = view.getProcessedAt();
        }

        public String getEventId() {
            return eventId;
        }

        public String getEventType() {
            return eventType;
        }

        public String getStatus() {
            return status;
        }

        public int getAttempts() {
            return attempts;
        }

        public String getLastError() {
            return lastError;
        }

        public Instant getCreatedAt() {
            return createdAt;
        }

        /** Only meaningful while PENDING. */
        public Instant getNextAttemptAt() {
            return nextAttemptAt;
        }

        public Instant getProcessedAt() {
            return processedAt;
        }
    }
}
