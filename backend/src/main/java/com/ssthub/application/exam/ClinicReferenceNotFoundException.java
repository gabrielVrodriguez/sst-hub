package com.ssthub.application.exam;

/** The clinic does not know the exam's reference. */
public class ClinicReferenceNotFoundException extends ClinicIntegrationException {

    public ClinicReferenceNotFoundException() {
        super("A clínica não encontrou este protocolo. Confira o protocolo do exame.");
    }

    @Override
    public ClinicRequestOutcome getOutcome() {
        return ClinicRequestOutcome.NOT_FOUND;
    }
}
