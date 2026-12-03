package com.ssthub.application.health;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HealthCheckServiceTest {

    private static final Duration TIMEOUT = Duration.ofMillis(300);

    @Mock
    private HealthProbe database;

    @Mock
    private HealthProbe clinicProvider;

    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        executor = Executors.newCachedThreadPool();
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
    }

    private HealthCheckService serviceWith(HealthProbe... probes) {
        return new HealthCheckService(Arrays.asList(probes), executor, TIMEOUT);
    }

    @Test
    @DisplayName("overall status is UP when every dependency is up")
    void allDependenciesUp() {
        when(database.check()).thenReturn(DependencyHealth.up("database"));
        when(clinicProvider.check()).thenReturn(DependencyHealth.up("clinicProvider"));

        HealthReport report = serviceWith(database, clinicProvider).check();

        assertEquals(HealthStatus.UP, report.getStatus());
        assertEquals(2, report.getDependencies().size());
        assertTrue(report.getDependencies().stream().allMatch(DependencyHealth::isUp));
    }

    @Test
    @DisplayName("overall status is DOWN when one dependency is down, and the others keep their status")
    void oneDependencyDown() {
        when(database.check()).thenReturn(DependencyHealth.up("database"));
        when(clinicProvider.check()).thenReturn(DependencyHealth.down("clinicProvider", "Provider unreachable"));

        HealthReport report = serviceWith(database, clinicProvider).check();

        assertEquals(HealthStatus.DOWN, report.getStatus());
        assertTrue(find(report, "database").isUp());
        assertEquals("Provider unreachable", find(report, "clinicProvider").getDetail());
    }

    @Test
    @DisplayName("a probe that throws is reported DOWN without leaking the exception message")
    void probeThrowing() {
        when(database.name()).thenReturn("database");
        when(database.check()).thenThrow(new IllegalStateException("jdbc:mysql://secret-host user=admin"));

        HealthReport report = serviceWith(database).check();

        DependencyHealth health = find(report, "database");
        assertFalse(health.isUp());
        assertEquals("Check failed: IllegalStateException", health.getDetail());
        assertFalse(health.getDetail().contains("secret"));
    }

    @Test
    @DisplayName("a hung probe is reported DOWN once the timeout elapses")
    void probeTimingOut() {
        when(clinicProvider.name()).thenReturn("clinicProvider");
        when(clinicProvider.check()).thenAnswer(invocation -> {
            Thread.sleep(5_000);
            return DependencyHealth.up("clinicProvider");
        });

        long start = System.nanoTime();
        HealthReport report = serviceWith(clinicProvider).check();
        long elapsedMillis = (System.nanoTime() - start) / 1_000_000;

        assertEquals(HealthStatus.DOWN, report.getStatus());
        assertEquals("Check timed out after 300 ms", find(report, "clinicProvider").getDetail());
        assertTrue(elapsedMillis < 2_000, "health check must not wait for the hung probe: " + elapsedMillis + " ms");
    }

    @Test
    @DisplayName("an up dependency carries no error detail")
    void upDependencyHasNoDetail() {
        assertNull(DependencyHealth.up("database").getDetail());
    }

    @Test
    @DisplayName("with no probes registered the system is UP")
    void noProbes() {
        HealthReport report = new HealthCheckService(Collections.<HealthProbe>emptyList(), executor, TIMEOUT).check();

        assertEquals(HealthStatus.UP, report.getStatus());
    }

    private static DependencyHealth find(HealthReport report, String name) {
        return report.getDependencies().stream()
                .filter(dependency -> dependency.getName().equals(name))
                .findFirst()
                .orElseThrow(() -> new AssertionError("missing dependency " + name));
    }
}
