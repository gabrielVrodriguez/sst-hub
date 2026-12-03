package com.ssthub.adapters.inbound.rest.company;

import com.ssthub.adapters.inbound.rest.validation.OnCreate;
import com.ssthub.adapters.inbound.rest.validation.ValidCnpj;
import com.ssthub.application.company.CompanyCommand;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/** Body of POST /api/companies and PUT /api/companies/{id}. The CNPJ is required only on creation. */
public class CompanyRequest {

    @NotBlank(message = "Razão social é obrigatória.")
    @Size(max = 150, message = "Razão social deve ter no máximo 150 caracteres.")
    private String legalName;

    @Size(max = 150, message = "Nome fantasia deve ter no máximo 150 caracteres.")
    private String tradeName;

    @NotBlank(groups = OnCreate.class, message = "CNPJ é obrigatório.")
    @ValidCnpj
    private String cnpj;

    public CompanyCommand toCommand() {
        return new CompanyCommand(legalName, tradeName, cnpj);
    }

    public String getLegalName() {
        return legalName;
    }

    public void setLegalName(String legalName) {
        this.legalName = legalName;
    }

    public String getTradeName() {
        return tradeName;
    }

    public void setTradeName(String tradeName) {
        this.tradeName = tradeName;
    }

    public String getCnpj() {
        return cnpj;
    }

    public void setCnpj(String cnpj) {
        this.cnpj = cnpj;
    }
}
