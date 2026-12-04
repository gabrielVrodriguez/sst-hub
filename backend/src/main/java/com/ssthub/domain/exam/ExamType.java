package com.ssthub.domain.exam;

/** Occupational exam categories used in Brazilian occupational-health programs. */
public enum ExamType {
    ADMISSION("Admissional"),
    PERIODIC("Periódico"),
    RETURN_TO_WORK("Retorno ao trabalho"),
    RISK_CHANGE("Mudança de risco ocupacional"),
    DISMISSAL("Demissional");

    private final String label;

    ExamType(String label) {
        this.label = label;
    }

    /** User-facing (pt-BR) name. */
    public String getLabel() {
        return label;
    }
}
