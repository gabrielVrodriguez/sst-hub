package com.ssthub.application.health;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Use case: checks every registered dependency and aggregates the result.
 *
 * <p>Probes run in parallel and share one deadline, so a slow or hung dependency cannot block
 * the report for longer than {@code timeout}. A probe that throws, times out or cannot be
 * scheduled is reported as {@code DOWN} with a generic summary that never exposes the
 * exception message.
 */
public class HealthCheckService {

    private final List<HealthProbe> probes;
    private final ExecutorService executor;
    private final Duration timeout;

    public HealthCheckService(List<HealthProbe> probes, ExecutorService executor, Duration timeout) {
        this.probes = new ArrayList<>(Objects.requireNonNull(probes, "probes"));
        this.executor = Objects.requireNonNull(executor, "executor");
        this.timeout = Objects.requireNonNull(timeout, "timeout");
    }

    public HealthReport check() {
        long deadline = System.nanoTime() + timeout.toNanos();

        Map<HealthProbe, Future<DependencyHealth>> running = new LinkedHashMap<>();
        List<DependencyHealth> results = new ArrayList<>();
        for (HealthProbe probe : probes) {
            try {
                running.put(probe, executor.submit(probe::check));
            } catch (RejectedExecutionException e) {
                results.add(DependencyHealth.down(probe.name(), "Check could not be scheduled"));
            }
        }

        for (Map.Entry<HealthProbe, Future<DependencyHealth>> entry : running.entrySet()) {
            results.add(await(entry.getKey(), entry.getValue(), deadline));
        }
        return new HealthReport(results);
    }

    private DependencyHealth await(HealthProbe probe, Future<DependencyHealth> future, long deadline) {
        try {
            long remaining = Math.max(0L, deadline - System.nanoTime());
            DependencyHealth health = future.get(remaining, TimeUnit.NANOSECONDS);
            return health != null ? health : DependencyHealth.down(probe.name(), "Check returned no result");
        } catch (TimeoutException e) {
            future.cancel(true);
            return DependencyHealth.down(probe.name(), "Check timed out after " + timeout.toMillis() + " ms");
        } catch (ExecutionException e) {
            return DependencyHealth.down(probe.name(), "Check failed: " + e.getCause().getClass().getSimpleName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            future.cancel(true);
            return DependencyHealth.down(probe.name(), "Check interrupted");
        }
    }
}
