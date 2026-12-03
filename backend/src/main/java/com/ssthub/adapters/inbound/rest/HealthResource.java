package com.ssthub.adapters.inbound.rest;

import com.ssthub.application.health.HealthCheckService;
import com.ssthub.application.health.HealthReport;

import javax.enterprise.context.RequestScoped;
import javax.inject.Inject;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;

/**
 * {@code GET /api/health}: 200 when every dependency is up, 503 otherwise.
 */
@Path("health")
@RequestScoped
public class HealthResource {

    private HealthCheckService healthCheckService;

    /**
     * Required by CDI for proxying and by RESTEasy's resource validation, which only accepts
     * public constructors. Instances are still created by CDI through the {@code @Inject} constructor.
     */
    public HealthResource() {
    }

    @Inject
    public HealthResource(HealthCheckService healthCheckService) {
        this.healthCheckService = healthCheckService;
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response health() {
        HealthReport report = healthCheckService.check();
        return Response.status(statusFor(report))
                .entity(HealthResponse.from(report))
                .build();
    }

    static Response.Status statusFor(HealthReport report) {
        return report.isUp() ? Response.Status.OK : Response.Status.SERVICE_UNAVAILABLE;
    }
}
