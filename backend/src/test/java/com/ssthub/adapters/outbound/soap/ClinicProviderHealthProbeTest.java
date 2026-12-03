package com.ssthub.adapters.outbound.soap;

import com.ssthub.adapters.outbound.soap.clinic.ClinicResultPortType;
import com.ssthub.adapters.outbound.soap.clinic.PingResult;
import com.ssthub.application.health.DependencyHealth;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.xml.ws.WebServiceException;
import java.net.ConnectException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClinicProviderHealthProbeTest {

    @Mock
    private ClinicResultPortType port;

    @Test
    @DisplayName("an OK ping reports UP")
    void okPingIsUp() {
        PingResult ok = new PingResult();
        ok.setStatus("OK");
        when(port.ping()).thenReturn(ok);

        DependencyHealth health = new ClinicProviderHealthProbe(port).check();

        assertTrue(health.isUp());
        assertEquals("clinicProvider", health.getName());
    }

    @Test
    @DisplayName("an unexpected ping status reports DOWN")
    void unexpectedStatusIsDown() {
        PingResult degraded = new PingResult();
        degraded.setStatus("MAINTENANCE");
        when(port.ping()).thenReturn(degraded);

        DependencyHealth health = new ClinicProviderHealthProbe(port).check();

        assertFalse(health.isUp());
        assertEquals("Unexpected ping response from clinic provider", health.getDetail());
    }

    @Test
    @DisplayName("a transport failure reports DOWN with the root cause type only")
    void transportFailureIsDown() {
        when(port.ping()).thenThrow(new WebServiceException("Could not send Message to http://internal-host:8080",
                new ConnectException("Connection refused")));

        DependencyHealth health = new ClinicProviderHealthProbe(port).check();

        assertFalse(health.isUp());
        assertEquals("Clinic provider unavailable (ConnectException)", health.getDetail());
    }
}
