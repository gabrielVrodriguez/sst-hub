package com.ssthub.adapters.outbound.soap;

import com.ssthub.adapters.outbound.soap.clinic.ClinicResultPortType;
import com.ssthub.adapters.outbound.soap.clinic.PingResult;
import com.ssthub.application.health.DependencyHealth;
import com.ssthub.application.health.HealthProbe;

import javax.enterprise.context.ApplicationScoped;
import javax.xml.ws.WebServiceException;

/**
 * Checks the mock clinic SOAP provider by invoking its {@code ping} operation.
 */
@ApplicationScoped
public class ClinicProviderHealthProbe implements HealthProbe {

    static final String NAME = "clinicProvider";
    static final String EXPECTED_STATUS = "OK";

    private final ClinicSoapClientFactory clientFactory;
    private volatile ClinicResultPortType port;

    /** Used by CDI. */
    public ClinicProviderHealthProbe() {
        this(new ClinicSoapClientFactory());
    }

    ClinicProviderHealthProbe(ClinicSoapClientFactory clientFactory) {
        this.clientFactory = clientFactory;
    }

    ClinicProviderHealthProbe(ClinicResultPortType port) {
        this.clientFactory = null;
        this.port = port;
    }

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public DependencyHealth check() {
        try {
            PingResult result = port().ping();
            if (result == null || !EXPECTED_STATUS.equals(result.getStatus())) {
                return DependencyHealth.down(NAME, "Unexpected ping response from clinic provider");
            }
            return DependencyHealth.up(NAME);
        } catch (WebServiceException e) {
            return DependencyHealth.down(NAME, "Clinic provider unavailable (" + rootCauseName(e) + ")");
        }
    }

    /** The port is created lazily and reused; creating it parses the WSDL. */
    private ClinicResultPortType port() {
        ClinicResultPortType current = port;
        if (current == null) {
            synchronized (this) {
                current = port;
                if (current == null) {
                    current = clientFactory.createPort();
                    port = current;
                }
            }
        }
        return current;
    }

    private static String rootCauseName(Throwable error) {
        Throwable root = error;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        return root.getClass().getSimpleName();
    }
}
