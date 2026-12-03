package com.ssthub.application.company;

/**
 * Input for registering or updating a company. On update, {@code cnpj} is optional and, when
 * present, must match the stored CNPJ (it cannot change).
 */
public final class CompanyCommand {

    private final String legalName;
    private final String tradeName;
    private final String cnpj;

    public CompanyCommand(String legalName, String tradeName, String cnpj) {
        this.legalName = legalName;
        this.tradeName = tradeName;
        this.cnpj = cnpj;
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
