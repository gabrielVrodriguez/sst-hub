package com.ssthub.adapters.inbound.rest;

import com.ssthub.application.health.DependencyHealth;
import com.ssthub.application.health.HealthReport;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * JSON body of {@code GET /api/health}:
 * <pre>{"status":"DOWN","dependencies":{"database":{"status":"UP"},"clinicProvider":{"status":"DOWN","detail":"..."}}}</pre>
 * JSON-B omits {@code null} fields, so {@code detail} only appears for dependencies that are down.
 */
public class HealthResponse {

    private String status;
    private Map<String, Dependency> dependencies = new LinkedHashMap<>();

    public static HealthResponse from(HealthReport report) {
        HealthResponse response = new HealthResponse();
        response.status = report.getStatus().name();
        for (DependencyHealth dependency : report.getDependencies()) {
            response.dependencies.put(dependency.getName(),
                    new Dependency(dependency.getStatus().name(), dependency.getDetail()));
        }
        return response;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Map<String, Dependency> getDependencies() {
        return dependencies;
    }

    public void setDependencies(Map<String, Dependency> dependencies) {
        this.dependencies = dependencies;
    }

    public static class Dependency {

        private String status;
        private String detail;

        public Dependency() {
        }

        Dependency(String status, String detail) {
            this.status = status;
            this.detail = detail;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public String getDetail() {
            return detail;
        }

        public void setDetail(String detail) {
            this.detail = detail;
        }
    }
}
