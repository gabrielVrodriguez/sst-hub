package com.ssthub.application.health;

/**
 * Outbound port: checks whether one external dependency is available.
 *
 * <p>Implementations live in adapters (database, SOAP provider, ...). They should translate
 * failures into {@link DependencyHealth#down(String, String)} with a safe summary; unexpected
 * exceptions and slow checks are contained by {@link HealthCheckService}.
 */
public interface HealthProbe {

    /** Stable dependency name exposed in the health report, e.g. {@code database}. */
    String name();

    DependencyHealth check();
}
