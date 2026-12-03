package com.ssthub.application.exam;

/** The clinic could not be reached or did not answer in time. */
public class ClinicUnavailableException extends ClinicIntegrationException {

    private final String technicalSummary;

    /** @param technicalSummary short cause for the request log (e.g. "SocketTimeoutException"), never hosts or payloads */
    public ClinicUnavailableException(String technicalSummary) {
        super("A clínica não respondeu. Tente novamente em alguns instantes.");
        this.technicalSummary = technicalSummary;
    }

    public String getTechnicalSummary() {
        return technicalSummary;
    }

    @Override
    public ClinicRequestOutcome getOutcome() {
        return ClinicRequestOutcome.UNAVAILABLE;
    }
}
