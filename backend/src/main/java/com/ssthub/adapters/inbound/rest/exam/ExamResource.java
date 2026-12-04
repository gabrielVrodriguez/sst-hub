package com.ssthub.adapters.inbound.rest.exam;

import com.ssthub.adapters.inbound.rest.PageResponse;
import com.ssthub.adapters.inbound.rest.QueryParamsAccess;
import com.ssthub.adapters.inbound.rest.RestApplication;
import com.ssthub.adapters.inbound.rest.aso.AsoResponse;
import com.ssthub.adapters.inbound.rest.validation.RequestValidator;
import com.ssthub.application.aso.AsoDetails;
import com.ssthub.application.aso.AsoService;
import com.ssthub.application.exam.ExamDetails;
import com.ssthub.application.exam.ExamResultService;
import com.ssthub.application.exam.ExamSearchCriteria;
import com.ssthub.application.exam.ExamService;
import com.ssthub.application.exam.ScheduleExamCommand;
import com.ssthub.domain.exam.ExamStatus;
import com.ssthub.domain.exam.ExamType;

import javax.enterprise.context.RequestScoped;
import javax.inject.Inject;
import javax.validation.groups.Default;
import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.UriInfo;

/**
 * Exams: {@code /api/exams}. Transitions are explicit commands (task-based API) mirroring the
 * domain actions instead of a generic status update; each takes the version the client loaded.
 */
@Path("exams")
@RequestScoped
@Produces(RestApplication.JSON_UTF8)
@Consumes(MediaType.APPLICATION_JSON)
public class ExamResource {

    private ExamService exams;
    private ExamResultService results;
    private AsoService asos;
    private RequestValidator validator;

    /** Required by CDI proxying and RESTEasy resource validation; CDI uses the {@code @Inject} constructor. */
    public ExamResource() {
    }

    @Inject
    public ExamResource(ExamService exams, ExamResultService results, AsoService asos, RequestValidator validator) {
        this.exams = exams;
        this.results = results;
        this.asos = asos;
        this.validator = validator;
    }

    @POST
    public Response schedule(ScheduleExamRequest request, @Context UriInfo uriInfo) {
        validator.validate(request);
        ExamType type = QueryParamsAccess.optionalEnum("examType", request.getExamType(), ExamType.class);
        ExamDetails details = exams.schedule(new ScheduleExamCommand(request.getEmployeeId(), type,
                request.getScheduledDate(), request.getClinicReference()));
        return Response.created(uriInfo.getAbsolutePathBuilder().path(String.valueOf(details.getExam().getId())).build())
                .entity(ExamResponse.from(details))
                .build();
    }

    @GET
    public PageResponse<ExamListItem> search(@QueryParam("employeeId") String employeeId,
                                             @QueryParam("companyId") String companyId,
                                             @QueryParam("status") String status,
                                             @QueryParam("type") String type,
                                             @QueryParam("page") String page,
                                             @QueryParam("size") String size) {
        ExamSearchCriteria criteria = new ExamSearchCriteria(
                QueryParamsAccess.optionalId("employeeId", employeeId),
                QueryParamsAccess.optionalId("companyId", companyId),
                QueryParamsAccess.optionalEnum("status", status, ExamStatus.class),
                QueryParamsAccess.optionalEnum("type", type, ExamType.class));
        return PageResponse.from(exams.search(criteria, QueryParamsAccess.page(page, size)), ExamListItem::from);
    }

    @GET
    @Path("{id}")
    public ExamResponse get(@PathParam("id") Long id) {
        return ExamResponse.from(exams.get(id));
    }

    @POST
    @Path("{id}/performed")
    public ExamResponse markPerformed(@PathParam("id") Long id, ExamActionRequest request) {
        validator.validate(request);
        return ExamResponse.from(exams.markPerformed(id, request.getVersion()));
    }

    @POST
    @Path("{id}/reschedule")
    public ExamResponse reschedule(@PathParam("id") Long id, ExamActionRequest request) {
        validator.validate(request, Default.class, ExamActionRequest.Reschedule.class);
        return ExamResponse.from(exams.reschedule(id, request.getVersion(), request.getScheduledDate()));
    }

    @POST
    @Path("{id}/cancel")
    public ExamResponse cancel(@PathParam("id") Long id, ExamActionRequest request) {
        validator.validate(request, Default.class, ExamActionRequest.Cancel.class);
        return ExamResponse.from(exams.cancel(id, request.getVersion(), request.getReason()));
    }

    /**
     * Asks the clinic for the result. 200 with outcome COMPLETED (exam completed) or PENDING (not
     * released yet); integration failures are 422/503/502 and never change the exam.
     */
    @POST
    @Path("{id}/request-result")
    public ResultRequestResponse requestResult(@PathParam("id") Long id, ExamActionRequest request) {
        validator.validate(request);
        return ResultRequestResponse.from(results.requestResult(id, request.getVersion()));
    }

    /**
     * Issues the ASO of a completed exam (201, Location {@code /api/asos/{asoId}}). The request has
     * no body, so any content type is accepted.
     */
    @POST
    @Path("{id}/aso")
    @Consumes(MediaType.WILDCARD)
    public Response issueAso(@PathParam("id") Long id, @Context UriInfo uriInfo) {
        AsoDetails details = asos.issue(id);
        return Response.created(uriInfo.getBaseUriBuilder().path("asos").path(String.valueOf(details.getAso().getId())).build())
                .entity(AsoResponse.from(details))
                .build();
    }

    @PUT
    @Path("{id}/clinic-reference")
    public ExamResponse assignClinicReference(@PathParam("id") Long id, ExamActionRequest request) {
        validator.validate(request);
        return ExamResponse.from(exams.assignClinicReference(id, request.getVersion(), request.getClinicReference()));
    }
}
