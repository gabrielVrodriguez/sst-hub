package com.ssthub.adapters.inbound.rest.aso;

import com.ssthub.adapters.inbound.rest.PageResponse;
import com.ssthub.adapters.inbound.rest.QueryParamsAccess;
import com.ssthub.adapters.inbound.rest.RestApplication;
import com.ssthub.application.aso.AsoSearchCriteria;
import com.ssthub.application.aso.AsoService;
import com.ssthub.domain.exam.ProfessionalConclusion;

import javax.enterprise.context.RequestScoped;
import javax.inject.Inject;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;

/** Issued ASOs (issuance itself is an exam action: {@code POST /api/exams/{id}/aso}). */
@Path("asos")
@RequestScoped
@Produces(RestApplication.JSON_UTF8)
public class AsoResource {

    private AsoService asos;

    /** Required by CDI proxying and RESTEasy resource validation; CDI uses the {@code @Inject} constructor. */
    public AsoResource() {
    }

    @Inject
    public AsoResource(AsoService asos) {
        this.asos = asos;
    }

    @GET
    public PageResponse<AsoListItem> search(@QueryParam("companyId") String companyId,
                                            @QueryParam("employeeId") String employeeId,
                                            @QueryParam("conclusion") String conclusion,
                                            @QueryParam("page") String page,
                                            @QueryParam("size") String size) {
        AsoSearchCriteria criteria = new AsoSearchCriteria(
                QueryParamsAccess.optionalId("companyId", companyId),
                QueryParamsAccess.optionalId("employeeId", employeeId),
                QueryParamsAccess.optionalEnum("conclusion", conclusion, ProfessionalConclusion.class));
        return PageResponse.from(asos.search(criteria, QueryParamsAccess.page(page, size)), AsoListItem::from);
    }

    @GET
    @Path("{id}")
    public AsoResponse get(@PathParam("id") Long id) {
        return AsoResponse.from(asos.get(id));
    }
}
