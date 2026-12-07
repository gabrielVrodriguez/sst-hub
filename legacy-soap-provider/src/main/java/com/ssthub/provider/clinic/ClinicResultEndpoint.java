package com.ssthub.provider.clinic;

import com.ssthub.provider.clinic.contract.ClinicReferenceNotFound;
import com.ssthub.provider.clinic.contract.ClinicReferenceNotFoundException;
import com.ssthub.provider.clinic.contract.ClinicResultPortType;
import com.ssthub.provider.clinic.contract.ExamResult;
import com.ssthub.provider.clinic.contract.PingResult;
import com.ssthub.provider.clinic.contract.ProfessionalConclusion;
import com.ssthub.provider.clinic.contract.ResultStatus;

import javax.jws.WebService;
import javax.xml.datatype.DatatypeConfigurationException;
import javax.xml.datatype.DatatypeFactory;
import javax.xml.datatype.XMLGregorianCalendar;
import java.time.Clock;
import java.time.Instant;
import java.util.GregorianCalendar;
import java.util.TimeZone;

/**
 * SOAP endpoint of the mock clinic, implementing the WSDL-first contract
 * {@code urn:ssthub:clinic:v1}. Generated contract types are used only here.
 */
@WebService(
        serviceName = "ClinicResultService",
        portName = "ClinicResultPort",
        targetNamespace = "urn:ssthub:clinic:v1",
        endpointInterface = "com.ssthub.provider.clinic.contract.ClinicResultPortType",
        wsdlLocation = "WEB-INF/wsdl/clinic-result-service.wsdl")
public class ClinicResultEndpoint implements ClinicResultPortType {

    static final String STATUS_OK = "OK";

    private final SyntheticResultCatalog catalog;
    private final Clock clock;
    private final DatatypeFactory datatypeFactory;

    /** Used by the server: JAX-WS endpoints require a public no-argument constructor. */
    public ClinicResultEndpoint() {
        this(new SyntheticResultCatalog(), Clock.systemUTC());
    }

    ClinicResultEndpoint(SyntheticResultCatalog catalog, Clock clock) {
        this.catalog = catalog;
        this.clock = clock;
        this.datatypeFactory = newDatatypeFactory();
    }

    @Override
    public PingResult ping() {
        PingResult result = new PingResult();
        result.setStatus(STATUS_OK);
        result.setServerTime(toXml(clock.instant()));
        return result;
    }

    @Override
    public ExamResult getExamResult(String clinicReference) throws ClinicReferenceNotFoundException {
        SyntheticResult result = catalog.findByReference(clinicReference)
                .orElseThrow(() -> notFound(clinicReference));
        waitFor(result);
        return toContract(result);
    }

    private ExamResult toContract(SyntheticResult result) {
        ExamResult examResult = new ExamResult();
        examResult.setExternalReference(result.getReference());
        examResult.setResultStatus(ResultStatus.fromValue(result.getStatus().name()));
        if (result.getStatus() == SyntheticResult.Status.COMPLETED) {
            if (result.getConclusion() != null) {
                examResult.setProfessionalConclusion(ProfessionalConclusion.fromValue(result.getConclusion().name()));
            }
            examResult.setResultTimestamp(toXml(result.getResultTimestamp()));
            examResult.setProfessionalId(result.getProfessionalId());
        }
        return examResult;
    }

    /** Simulates a slow clinic for references that request it. */
    private static void waitFor(SyntheticResult result) {
        long delayMillis = result.getResponseDelay().toMillis();
        if (delayMillis <= 0) {
            return;
        }
        try {
            Thread.sleep(delayMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static ClinicReferenceNotFoundException notFound(String clinicReference) {
        ClinicReferenceNotFound detail = new ClinicReferenceNotFound();
        detail.setClinicReference(clinicReference);
        return new ClinicReferenceNotFoundException("Clinic reference not found: " + clinicReference, detail);
    }

    private XMLGregorianCalendar toXml(Instant instant) {
        GregorianCalendar calendar = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
        calendar.setTimeInMillis(instant.toEpochMilli());
        return datatypeFactory.newXMLGregorianCalendar(calendar);
    }

    private static DatatypeFactory newDatatypeFactory() {
        try {
            return DatatypeFactory.newInstance();
        } catch (DatatypeConfigurationException e) {
            throw new IllegalStateException("XML datatype factory unavailable", e);
        }
    }
}
