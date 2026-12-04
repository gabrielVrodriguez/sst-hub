package com.ssthub.domain.exam;

/** Professional conclusion returned by the clinic. SST Hub stores it as received; it never infers aptitude. */
public enum ProfessionalConclusion {
    FIT("Apto"),
    UNFIT("Inapto");

    private final String label;

    ProfessionalConclusion(String label) {
        this.label = label;
    }

    /** User-facing (pt-BR) name. */
    public String getLabel() {
        return label;
    }
}
