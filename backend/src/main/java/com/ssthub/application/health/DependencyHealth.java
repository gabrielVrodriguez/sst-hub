package com.ssthub.application.health;

import java.util.Objects;

/**
 * Result of checking one dependency. A {@code DOWN} result carries a short, safe summary:
 * no stack traces, credentials or personal data.
 */
public final class DependencyHealth {

    private final String name;
    private final HealthStatus status;
    private final String detail;

    private DependencyHealth(String name, HealthStatus status, String detail) {
        this.name = Objects.requireNonNull(name, "name");
        this.status = Objects.requireNonNull(status, "status");
        this.detail = detail;
    }

    public static DependencyHealth up(String name) {
        return new DependencyHealth(name, HealthStatus.UP, null);
    }

    public static DependencyHealth down(String name, String detail) {
        return new DependencyHealth(name, HealthStatus.DOWN, Objects.requireNonNull(detail, "detail"));
    }

    public String getName() {
        return name;
    }

    public HealthStatus getStatus() {
        return status;
    }

    public boolean isUp() {
        return status == HealthStatus.UP;
    }

    /** Error summary; {@code null} when the dependency is up. */
    public String getDetail() {
        return detail;
    }
}
