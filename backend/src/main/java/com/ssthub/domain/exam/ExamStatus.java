package com.ssthub.domain.exam;

/** Lifecycle of an occupational exam. COMPLETED and CANCELLED are terminal. */
public enum ExamStatus {
    SCHEDULED("Agendado"),
    RESULT_PENDING("Aguardando resultado"),
    COMPLETED("Concluído"),
    CANCELLED("Cancelado");

    private final String label;

    ExamStatus(String label) {
        this.label = label;
    }

    /** Open exams still expect an action (performing it, or a result). */
    public boolean isOpen() {
        return this == SCHEDULED || this == RESULT_PENDING;
    }

    /** User-facing (pt-BR) name. */
    public String getLabel() {
        return label;
    }
}
