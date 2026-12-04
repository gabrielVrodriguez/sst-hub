package com.ssthub.application.exam;

import com.ssthub.domain.exam.ExamResult;

import java.util.Objects;

/** A usable clinic answer: a validated completed result, or "not released yet". */
public final class ClinicResultLookup {

    private final ExamResult result;

    private ClinicResultLookup(ExamResult result) {
        this.result = result;
    }

    public static ClinicResultLookup completed(ExamResult result) {
        return new ClinicResultLookup(Objects.requireNonNull(result, "result"));
    }

    public static ClinicResultLookup pending() {
        return new ClinicResultLookup(null);
    }

    public boolean isCompleted() {
        return result != null;
    }

    /** Present only when completed. */
    public ExamResult getResult() {
        return result;
    }
}
