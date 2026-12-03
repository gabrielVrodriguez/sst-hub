package com.ssthub.application.health;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Aggregated health: the overall status is {@code UP} only when every dependency is up. */
public final class HealthReport {

    private final List<DependencyHealth> dependencies;

    public HealthReport(List<DependencyHealth> dependencies) {
        this.dependencies = Collections.unmodifiableList(new ArrayList<>(dependencies));
    }

    public HealthStatus getStatus() {
        for (DependencyHealth dependency : dependencies) {
            if (!dependency.isUp()) {
                return HealthStatus.DOWN;
            }
        }
        return HealthStatus.UP;
    }

    public boolean isUp() {
        return getStatus() == HealthStatus.UP;
    }

    public List<DependencyHealth> getDependencies() {
        return dependencies;
    }
}
