package com.ssthub.adapters.inbound.rest.outbox;

import com.ssthub.adapters.inbound.rest.PageResponse;
import com.ssthub.adapters.inbound.rest.QueryParamsAccess;
import com.ssthub.adapters.inbound.rest.RestApplication;
import com.ssthub.adapters.inbound.rest.validation.RequestValidator;
import com.ssthub.application.outbox.OutboxEventStatus;
import com.ssthub.application.outbox.OutboxService;
import com.ssthub.application.outbox.TargetMode;

import javax.enterprise.context.RequestScoped;
import javax.inject.Inject;
import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.MediaType;
import java.util.LinkedHashMap;
import java.util.Map;

/** Integration events (Transactional Outbox): inspection, manual retry and the simulated receiver. */
@Path("outbox")
@RequestScoped
@Produces(RestApplication.JSON_UTF8)
@Consumes(MediaType.APPLICATION_JSON)
public class OutboxResource {

    private OutboxService outbox;
    private RequestValidator validator;

    /** Required by CDI proxying and RESTEasy resource validation; CDI uses the {@code @Inject} constructor. */
    public OutboxResource() {
    }

    @Inject
    public OutboxResource(OutboxService outbox, RequestValidator validator) {
        this.outbox = outbox;
        this.validator = validator;
    }

    @GET
    public PageResponse<OutboxEventResponse> search(@QueryParam("status") String status,
                                                    @QueryParam("page") String page,
                                                    @QueryParam("size") String size) {
        return PageResponse.from(outbox.search(QueryParamsAccess.optionalEnum("status", status, OutboxEventStatus.class),
                QueryParamsAccess.page(page, size)), OutboxEventResponse::from);
    }

    /** Counts per status (every status present) and the total. */
    @GET
    @Path("summary")
    public Map<String, Long> summary() {
        Map<String, Long> body = new LinkedHashMap<>();
        long total = 0;
        for (Map.Entry<OutboxEventStatus, Long> entry : outbox.summary().entrySet()) {
            body.put(entry.getKey().name(), entry.getValue());
            total += entry.getValue();
        }
        body.put("TOTAL", total);
        return body;
    }

    /** Makes a FAILED event due again (409 INVALID_STATE_TRANSITION for any other status). No body. */
    @POST
    @Path("{eventId}/retry")
    @Consumes(MediaType.WILDCARD)
    public OutboxEventResponse retry(@PathParam("eventId") String eventId) {
        return OutboxEventResponse.from(outbox.retry(eventId));
    }

    @GET
    @Path("target")
    public TargetResponse target() {
        return TargetResponse.from(outbox.target());
    }

    @PUT
    @Path("target")
    public TargetResponse changeTarget(TargetRequest request) {
        validator.validate(request);
        return TargetResponse.from(outbox.changeTargetMode(QueryParamsAccess.optionalEnum("mode", request.getMode(), TargetMode.class)));
    }
}
