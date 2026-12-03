package com.ssthub.adapters.inbound.rest;

import com.ssthub.application.health.DependencyHealth;
import com.ssthub.application.health.HealthReport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.ws.rs.core.Response;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class HealthResourceTest {

    @Test
    @DisplayName("all dependencies up maps to HTTP 200")
    void upMapsToOk() {
        HealthReport report = new HealthReport(Arrays.asList(
                DependencyHealth.up("database"), DependencyHealth.up("clinicProvider")));

        assertEquals(Response.Status.OK, HealthResource.statusFor(report));
    }

    @Test
    @DisplayName("any dependency down maps to HTTP 503")
    void downMapsToServiceUnavailable() {
        HealthReport report = new HealthReport(Arrays.asList(
                DependencyHealth.up("database"), DependencyHealth.down("clinicProvider", "Provider unreachable")));

        assertEquals(Response.Status.SERVICE_UNAVAILABLE, HealthResource.statusFor(report));
    }

    @Test
    @DisplayName("the response body lists each dependency by name, with detail only when down")
    void responseBodyMapping() {
        HealthReport report = new HealthReport(Arrays.asList(
                DependencyHealth.up("database"), DependencyHealth.down("clinicProvider", "Provider unreachable")));

        HealthResponse body = HealthResponse.from(report);

        assertEquals("DOWN", body.getStatus());
        assertEquals("UP", body.getDependencies().get("database").getStatus());
        assertNull(body.getDependencies().get("database").getDetail());
        assertEquals("DOWN", body.getDependencies().get("clinicProvider").getStatus());
        assertEquals("Provider unreachable", body.getDependencies().get("clinicProvider").getDetail());
    }
}
