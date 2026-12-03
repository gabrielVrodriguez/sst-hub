package com.ssthub.adapters.inbound.rest.company;

import com.ssthub.adapters.inbound.rest.PageResponse;
import com.ssthub.adapters.inbound.rest.QueryParamsAccess;
import com.ssthub.adapters.inbound.rest.RestApplication;
import com.ssthub.adapters.inbound.rest.validation.OnCreate;
import com.ssthub.adapters.inbound.rest.validation.RequestValidator;
import com.ssthub.application.company.CompanyService;
import com.ssthub.domain.company.Company;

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

/** Company registry: {@code /api/companies}. */
@Path("companies")
@RequestScoped
@Produces(RestApplication.JSON_UTF8)
@Consumes(MediaType.APPLICATION_JSON)
public class CompanyResource {

    private CompanyService companies;
    private RequestValidator validator;

    /** Required by CDI proxying and RESTEasy resource validation; CDI uses the {@code @Inject} constructor. */
    public CompanyResource() {
    }

    @Inject
    public CompanyResource(CompanyService companies, RequestValidator validator) {
        this.companies = companies;
        this.validator = validator;
    }

    @POST
    public Response register(CompanyRequest request, @Context UriInfo uriInfo) {
        validator.validate(request, Default.class, OnCreate.class);
        Company company = companies.register(request.toCommand());
        return Response.created(uriInfo.getAbsolutePathBuilder().path(String.valueOf(company.getId())).build())
                .entity(CompanyResponse.from(company))
                .build();
    }

    @GET
    public PageResponse<CompanyResponse> search(@QueryParam("q") String term,
                                                @QueryParam("page") String page,
                                                @QueryParam("size") String size) {
        return PageResponse.from(companies.search(term, QueryParamsAccess.page(page, size)), CompanyResponse::from);
    }

    @GET
    @Path("{id}")
    public CompanyResponse get(@PathParam("id") Long id) {
        return CompanyResponse.from(companies.get(id));
    }

    @PUT
    @Path("{id}")
    public CompanyResponse update(@PathParam("id") Long id, CompanyRequest request) {
        validator.validate(request);
        return CompanyResponse.from(companies.update(id, request.toCommand()));
    }
}
