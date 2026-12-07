package com.ssthub.adapters.outbound.soap;

import com.ssthub.adapters.outbound.soap.clinic.ClinicResultPortType;
import com.ssthub.adapters.outbound.soap.clinic.ClinicResultService;

import javax.xml.ws.BindingProvider;
import java.util.Map;

/**
 * Creates configured JAX-WS client ports for the mock clinic.
 *
 * <p>The WSDL is loaded from the backend's own classpath copy, the endpoint address comes from
 * the {@value #ENDPOINT_PROPERTY} system property, and connect/read timeouts are always set so
 * a slow provider cannot hold a request thread indefinitely.
 */
public class ClinicSoapClientFactory {

    public static final String ENDPOINT_PROPERTY = "sst.clinic.endpoint";
    public static final String DEFAULT_ENDPOINT = "http://localhost:8080/legacy-soap-provider/ClinicResultService";

    static final int CONNECT_TIMEOUT_MILLIS = 2_000;
    static final int READ_TIMEOUT_MILLIS = 2_000;

    // Timeout keys differ between JAX-WS implementations: javax.xml.ws.client.* is honoured by
    // Apache CXF (WildFly), com.sun.xml.ws.* by the JAX-WS RI, and com.sun.xml.internal.ws.* by the
    // RI bundled in the JDK (used when no other implementation is on the classpath, e.g. in tests).
    private static final String[] CONNECT_TIMEOUT_KEYS = {
            "javax.xml.ws.client.connectionTimeout", "com.sun.xml.ws.connect.timeout", "com.sun.xml.internal.ws.connect.timeout"};
    private static final String[] READ_TIMEOUT_KEYS = {
            "javax.xml.ws.client.receiveTimeout", "com.sun.xml.ws.request.timeout", "com.sun.xml.internal.ws.request.timeout"};

    private final String endpoint;

    public ClinicSoapClientFactory() {
        this(System.getProperty(ENDPOINT_PROPERTY, DEFAULT_ENDPOINT));
    }

    ClinicSoapClientFactory(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public ClinicResultPortType createPort() {
        ClinicResultPortType port = new ClinicResultService().getClinicResultPort();
        configure(((BindingProvider) port).getRequestContext());
        return port;
    }

    void configure(Map<String, Object> requestContext) {
        requestContext.put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, endpoint);
        for (String key : CONNECT_TIMEOUT_KEYS) {
            requestContext.put(key, CONNECT_TIMEOUT_MILLIS);
        }
        for (String key : READ_TIMEOUT_KEYS) {
            requestContext.put(key, READ_TIMEOUT_MILLIS);
        }
    }
}
