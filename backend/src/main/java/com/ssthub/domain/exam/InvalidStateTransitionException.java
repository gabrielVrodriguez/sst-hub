package com.ssthub.domain.exam;

/** The requested action is not allowed from the exam's current status. */
public class InvalidStateTransitionException extends RuntimeException {

    private final ExamStatus currentStatus;

    /** @param action what was attempted, including its object (e.g. "reagendar um exame") */
    public InvalidStateTransitionException(ExamStatus currentStatus, String action) {
        super("Não é possível " + action + " com status \"" + currentStatus.getLabel() + "\".");
        this.currentStatus = currentStatus;
    }

    public ExamStatus getCurrentStatus() {
        return currentStatus;
    }
}
