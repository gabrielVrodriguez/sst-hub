package com.ssthub.infrastructure.config;

import com.ssthub.application.health.HealthCheckService;
import com.ssthub.application.health.HealthProbe;

import javax.annotation.Resource;
import javax.enterprise.concurrent.ManagedExecutorService;
import javax.enterprise.context.ApplicationScoped;
import javax.enterprise.inject.Any;
import javax.enterprise.inject.Instance;
import javax.enterprise.inject.Produces;
import javax.inject.Singleton;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Wires the framework-free {@link HealthCheckService} to container resources.
 *
 * <p>Every CDI bean implementing {@link HealthProbe} is collected automatically, so adding a
 * dependency check means adding one adapter class (open/closed). Probes run on the container's
 * managed executor, never on unmanaged threads.
 */
@ApplicationScoped
public class HealthCheckConfiguration {

    static final Duration PROBE_TIMEOUT = Duration.ofSeconds(3);

    @Resource
    private ManagedExecutorService executor;

    @Produces
    @Singleton
    HealthCheckService healthCheckService(@Any Instance<HealthProbe> probes) {
        List<HealthProbe> registered = new ArrayList<>();
        for (HealthProbe probe : probes) {
            registered.add(probe);
        }
        return new HealthCheckService(registered, executor, PROBE_TIMEOUT);
    }
}
