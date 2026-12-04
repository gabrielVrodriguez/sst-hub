package com.ssthub.adapters.outbound.soap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.xml.ws.BindingProvider;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class ClinicSoapClientFactoryTest {

    @Test
    @DisplayName("the request context carries the configured endpoint and connect/read timeouts")
    void configuresEndpointAndTimeouts() {
        Map<String, Object> context = new HashMap<>();

        new ClinicSoapClientFactory("http://clinic.test/ClinicResultService").configure(context);

        assertEquals("http://clinic.test/ClinicResultService", context.get(BindingProvider.ENDPOINT_ADDRESS_PROPERTY));
        assertEquals(ClinicSoapClientFactory.CONNECT_TIMEOUT_MILLIS, context.get("javax.xml.ws.client.connectionTimeout"));
        assertEquals(ClinicSoapClientFactory.READ_TIMEOUT_MILLIS, context.get("javax.xml.ws.client.receiveTimeout"));
        assertEquals(ClinicSoapClientFactory.CONNECT_TIMEOUT_MILLIS, context.get("com.sun.xml.ws.connect.timeout"));
        assertEquals(ClinicSoapClientFactory.READ_TIMEOUT_MILLIS, context.get("com.sun.xml.ws.request.timeout"));
        assertEquals(ClinicSoapClientFactory.READ_TIMEOUT_MILLIS, context.get("com.sun.xml.internal.ws.request.timeout"));
    }

    @Test
    @DisplayName("the backend's WSDL copy is identical to the provider's contract (v1)")
    void wsdlCopiesAreIdentical() throws IOException {
        Path consumerCopy = Paths.get("src/main/resources/wsdl/clinic-result-service.wsdl");
        Path providerContract = Paths.get("../legacy-soap-provider/src/main/webapp/WEB-INF/wsdl/clinic-result-service.wsdl");
        assumeTrue(Files.exists(providerContract), "provider module not available next to the backend");

        assertEquals(normalized(providerContract), normalized(consumerCopy),
                "The clinic contract changed: update the backend copy deliberately (or version the contract).");
    }

    private static String normalized(Path path) throws IOException {
        return new String(Files.readAllBytes(path), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }
}
