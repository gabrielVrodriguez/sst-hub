package com.ssthub.application.exam;

/**
 * Outbound port to the external clinic. Implementations translate the transport (SOAP) into this
 * contract: they return only validated answers and signal every failure with a
 * {@link ClinicIntegrationException} subtype.
 */
public interface ClinicResultGateway {

    /**
     * @throws ClinicReferenceNotFoundException if the clinic does not know the reference
     * @throws ClinicUnavailableException       if the clinic cannot be reached or does not answer in time
     * @throws ClinicInvalidResponseException   if the answer fails validation
     */
    ClinicResultLookup fetchResult(String clinicReference);
}
