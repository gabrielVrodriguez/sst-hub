package com.ssthub.adapters.inbound.rest.employee;

import com.ssthub.adapters.inbound.rest.PageResponse;
import com.ssthub.adapters.inbound.rest.QueryParamsAccess;
import com.ssthub.adapters.inbound.rest.RestApplication;
import com.ssthub.adapters.inbound.rest.validation.OnCreate;
import com.ssthub.adapters.inbound.rest.validation.RequestValidator;
import com.ssthub.application.employee.EmployeeSearchCriteria;
import com.ssthub.application.employee.EmployeeService;
import com.ssthub.application.employee.EmployeeWithCompany;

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

/** Employee registry: {@code /api/employees}. Lists expose only the masked CPF. */
@Path("employees")
@RequestScoped
@Produces(RestApplication.JSON_UTF8)
@Consumes(MediaType.APPLICATION_JSON)
public class EmployeeResource {

    private EmployeeService employees;
    private RequestValidator validator;

    /** Required by CDI proxying and RESTEasy resource validation; CDI uses the {@code @Inject} constructor. */
    public EmployeeResource() {
    }

    @Inject
    public EmployeeResource(EmployeeService employees, RequestValidator validator) {
        this.employees = employees;
        this.validator = validator;
    }

    @POST
    public Response register(EmployeeRequest request, @Context UriInfo uriInfo) {
        validator.validate(request, Default.class, OnCreate.class);
        EmployeeWithCompany created = employees.register(request.toCommand());
        return Response.created(uriInfo.getAbsolutePathBuilder().path(String.valueOf(created.getEmployee().getId())).build())
                .entity(EmployeeResponse.from(created))
                .build();
    }

    @GET
    public PageResponse<EmployeeListItem> search(@QueryParam("companyId") String companyId,
                                                 @QueryParam("q") String term,
                                                 @QueryParam("page") String page,
                                                 @QueryParam("size") String size) {
        EmployeeSearchCriteria criteria = new EmployeeSearchCriteria(QueryParamsAccess.optionalId("companyId", companyId), term);
        return PageResponse.from(employees.search(criteria, QueryParamsAccess.page(page, size)), EmployeeListItem::from);
    }

    @GET
    @Path("{id}")
    public EmployeeResponse get(@PathParam("id") Long id) {
        return EmployeeResponse.from(employees.get(id));
    }

    @PUT
    @Path("{id}")
    public EmployeeResponse update(@PathParam("id") Long id, EmployeeRequest request) {
        validator.validate(request);
        return EmployeeResponse.from(employees.update(id, request.toCommand()));
    }
}
