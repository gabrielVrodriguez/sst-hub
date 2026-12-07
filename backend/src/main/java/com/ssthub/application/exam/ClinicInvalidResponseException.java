package com.ssthub.application.exam;

/** The clinic answered, but the answer failed validation; it is never used to complete an exam. */
public class ClinicInvalidResponseException extends ClinicIntegrationException {

    private final String technicalSummary;

    /** @param technicalSummary what was wrong (e.g. "COMPLETED without professional conclusion"), for the request log */
    public ClinicInvalidResponseException(String technicalSummary) {
        super("A clínica retornou uma resposta inválida. O exame não foi alterado.");
        this.technicalSummary = technicalSummary;
    }

    public String getTechnicalSummary() {
        return technicalSummary;
    }

    @Override
    public ClinicRequestOutcome getOutcome() {
        return ClinicRequestOutcome.INVALID_RESPONSE;
    }
}
