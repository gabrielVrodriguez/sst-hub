package com.ssthub.adapters.inbound.rest.company;

import com.ssthub.domain.company.Company;

/** Company representation; the CNPJ is formatted for display ({@code XX.XXX.XXX/XXXX-00}). */
public class CompanyResponse {

    private Long id;
    private String legalName;
    private String tradeName;
    private String cnpj;

    public static CompanyResponse from(Company company) {
        CompanyResponse response = new CompanyResponse();
        response.id = company.getId();
        response.legalName = company.getLegalName();
        response.tradeName = company.getTradeName();
        response.cnpj = company.getCnpj().format();
        return response;
    }

    public Long getId() {
        return id;
    }

    public String getLegalName() {
        return legalName;
    }

    public String getTradeName() {
        return tradeName;
    }

    public String getCnpj() {
        return cnpj;
    }
}
