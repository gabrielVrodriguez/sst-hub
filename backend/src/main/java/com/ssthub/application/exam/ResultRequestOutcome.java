package com.ssthub.application.exam;

/** Answer to "request the result from the clinic": completed (exam completed) or still pending. */
public final class ResultRequestOutcome {

    private final ClinicRequestOutcome outcome;
    private final ExamDetails exam;

    public ResultRequestOutcome(ClinicRequestOutcome outcome, ExamDetails exam) {
        this.outcome = outcome;
        this.exam = exam;
    }

    public ClinicRequestOutcome getOutcome() {
        return outcome;
    }

    public ExamDetails getExam() {
        return exam;
    }
}
