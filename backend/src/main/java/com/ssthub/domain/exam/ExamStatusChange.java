package com.ssthub.domain.exam;

import java.time.Instant;
import java.util.Objects;

/** One entry of an exam's status history. {@code from} is null for the initial scheduling. */
public final class ExamStatusChange {

    private final ExamStatus from;
    private final ExamStatus to;
    private final Instant changedAt;
    private final String note;

    public ExamStatusChange(ExamStatus from, ExamStatus to, Instant changedAt, String note) {
        this.from = from;
        this.to = Objects.requireNonNull(to, "to");
        this.changedAt = Objects.requireNonNull(changedAt, "changedAt");
        this.note = note;
    }

    public ExamStatus getFrom() {
        return from;
    }

    public ExamStatus getTo() {
        return to;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public String getNote() {
        return note;
    }
}
