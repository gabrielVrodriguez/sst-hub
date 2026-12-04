package com.ssthub.adapters.outbound.persistence;

import com.ssthub.application.exam.ClinicRequestOutcome;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import java.time.Instant;

/** JPA mapping of {@code clinic_request_log}: append-only. */
@Entity
@Table(name = "clinic_request_log")
public class ClinicRequestLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "exam_id", nullable = false, updatable = false)
    private Long examId;

    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome", nullable = false, length = 20, updatable = false)
    private ClinicRequestOutcome outcome;

    @Column(name = "duration_ms", nullable = false, updatable = false)
    private int durationMs;

    @Column(name = "summary", length = 255, updatable = false)
    private String summary;

    protected ClinicRequestLogEntity() {
    }

    ClinicRequestLogEntity(Long examId, Instant requestedAt, ClinicRequestOutcome outcome, int durationMs, String summary) {
        this.examId = examId;
        this.requestedAt = requestedAt;
        this.outcome = outcome;
        this.durationMs = durationMs;
        this.summary = summary;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }

    public ClinicRequestOutcome getOutcome() {
        return outcome;
    }

    public int getDurationMs() {
        return durationMs;
    }

    public String getSummary() {
        return summary;
    }
}
