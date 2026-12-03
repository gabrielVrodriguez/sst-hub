package com.ssthub.adapters.outbound.soap;

import com.ssthub.adapters.outbound.soap.clinic.ClinicReferenceNotFound;
import com.ssthub.adapters.outbound.soap.clinic.ClinicReferenceNotFoundException;
import com.ssthub.adapters.outbound.soap.clinic.ClinicResultPortType;
import com.ssthub.adapters.outbound.soap.clinic.ExamResult;
import com.ssthub.adapters.outbound.soap.clinic.PingResult;
import com.ssthub.adapters.outbound.soap.clinic.ProfessionalConclusion;
import com.ssthub.adapters.outbound.soap.clinic.ResultStatus;
import com.ssthub.application.exam.ClinicInvalidResponseException;
import com.ssthub.application.exam.ClinicResultLookup;
import com.ssthub.application.exam.ClinicUnavailableException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.jws.WebService;
import javax.xml.datatype.DatatypeFactory;
import javax.xml.ws.Endpoint;
import java.io.IOException;
import java.net.ServerSocket;
import java.time.Instant;
import java.util.GregorianCalendar;
import java.util.TimeZone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises the SOAP adapter over real HTTP: a fake clinic implementing the generated contract is
 * published in-process with the JDK's JAX-WS {@link Endpoint}, so faults, timeouts and malformed
 * answers travel the same network path as in production (without WildFly).
 */
class SoapClinicResultGatewayTest {

    private static Endpoint endpoint;
    private static String address;

    /** Fake clinic; each test chooses the behavior by reference. */
    @WebService(serviceName = "ClinicResultService", portName = "ClinicResultPort", targetNamespace = "urn:ssthub:clinic:v1",
            endpointInterface = "com.ssthub.adapters.outbound.soap.clinic.ClinicResultPortType")
    public static class FakeClinic implements ClinicResultPortType {

        @Override
        public PingResult ping() {
            PingResult result = new PingResult();
            result.setStatus("OK");
            return result;
        }

        @Override
        public ExamResult getExamResult(String reference) throws ClinicReferenceNotFoundException {
            switch (reference) {
                case "FAKE-FIT":
                    return answer(reference, ResultStatus.COMPLETED, ProfessionalConclusion.FIT, true, "PRF-SIM-1");
                case "FAKE-PENDING":
                    return answer(reference, ResultStatus.PENDING, null, false, null);
                case "FAKE-NO-CONCLUSION":
                    return answer(reference, ResultStatus.COMPLETED, null, true, "PRF-SIM-1");
                case "FAKE-WRONG-REFERENCE":
                    return answer("SOMETHING-ELSE", ResultStatus.COMPLETED, ProfessionalConclusion.FIT, true, "PRF-SIM-1");
                case "FAKE-SLOW":
                    sleep(3_500);
                    return answer(reference, ResultStatus.COMPLETED, ProfessionalConclusion.FIT, true, "PRF-SIM-1");
                default:
                    ClinicReferenceNotFound detail = new ClinicReferenceNotFound();
                    detail.setClinicReference(reference);
                    throw new ClinicReferenceNotFoundException("not found", detail);
            }
        }

        private static ExamResult answer(String reference, ResultStatus status, ProfessionalConclusion conclusion,
                                         boolean withTimestamp, String professional) {
            ExamResult result = new ExamResult();
            result.setExternalReference(reference);
            result.setResultStatus(status);
            result.setProfessionalConclusion(conclusion);
            result.setProfessionalId(professional);
            if (withTimestamp) {
                GregorianCalendar calendar = new GregorianCalendar(TimeZone.getTimeZone("UTC"));
                calendar.setTimeInMillis(Instant.parse("2026-12-03T14:00:00Z").toEpochMilli());
                try {
                    result.setResultTimestamp(DatatypeFactory.newInstance().newXMLGregorianCalendar(calendar));
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }
            return result;
        }

        private static void sleep(long millis) {
            try {
                Thread.sleep(millis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @BeforeAll
    static void publish() throws IOException {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        address = "http://127.0.0.1:" + port + "/clinic";
        endpoint = Endpoint.publish(address, new FakeClinic());
    }

    @AfterAll
    static void stop() {
        endpoint.stop();
    }

    private static SoapClinicResultGateway gateway(String url) {
        return new SoapClinicResultGateway(new ClinicSoapClientFactory(url));
    }

    @Test
    @DisplayName("a completed answer becomes a validated domain result")
    void completed() {
        ClinicResultLookup lookup = gateway(address).fetchResult("FAKE-FIT");

        assertTrue(lookup.isCompleted());
        assertEquals(com.ssthub.domain.exam.ProfessionalConclusion.FIT, lookup.getResult().getConclusion());
        assertEquals(Instant.parse("2026-12-03T14:00:00Z"), lookup.getResult().getResultAt());
        assertEquals("PRF-SIM-1", lookup.getResult().getProfessionalId());
    }

    @Test
    @DisplayName("a pending answer becomes a pending lookup")
    void pending() {
        assertFalse(gateway(address).fetchResult("FAKE-PENDING").isCompleted());
    }

    @Test
    @DisplayName("the contract fault becomes 'reference not found'")
    void notFound() {
        assertThrows(com.ssthub.application.exam.ClinicReferenceNotFoundException.class,
                () -> gateway(address).fetchResult("FAKE-UNKNOWN"));
    }

    @Test
    @DisplayName("answers failing validation never become results")
    void invalidAnswers() {
        ClinicInvalidResponseException noConclusion = assertThrows(ClinicInvalidResponseException.class,
                () -> gateway(address).fetchResult("FAKE-NO-CONCLUSION"));
        assertTrue(noConclusion.getTechnicalSummary().contains("sem conclusão"));
        assertThrows(ClinicInvalidResponseException.class, () -> gateway(address).fetchResult("FAKE-WRONG-REFERENCE"));
    }

    @Test
    @DisplayName("a clinic slower than the read timeout is reported unavailable without waiting for it")
    void slowClinic() {
        long start = System.nanoTime();
        ClinicUnavailableException error = assertThrows(ClinicUnavailableException.class,
                () -> gateway(address).fetchResult("FAKE-SLOW"));
        long elapsedMillis = (System.nanoTime() - start) / 1_000_000;

        assertTrue(elapsedMillis < 3_400, "gave up after " + elapsedMillis + " ms (read timeout is 2 s)");
        assertEquals("SocketTimeoutException", error.getTechnicalSummary());
    }

    @Test
    @DisplayName("an unreachable clinic is reported unavailable")
    void unreachable() throws IOException {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            closedPort = socket.getLocalPort();
        }
        assertThrows(ClinicUnavailableException.class,
                () -> gateway("http://127.0.0.1:" + closedPort + "/clinic").fetchResult("FAKE-FIT"));
    }
}
