package com.ssthub.application.employee;

/** Optional filters: company and a term matching name (case- and accent-insensitive), CPF digits or registration number. */
public final class EmployeeSearchCriteria {

    private final Long companyId;
    private final String term;

    public EmployeeSearchCriteria(Long companyId, String term) {
        this.companyId = companyId;
        this.term = term == null || term.trim().isEmpty() ? null : term.trim();
    }

    public Long getCompanyId() {
        return companyId;
    }

    public String getTerm() {
        return term;
    }
}
