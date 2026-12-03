package com.ssthub.application.aso;

import com.ssthub.domain.exam.ProfessionalConclusion;

/** Optional ASO filters (null means "any"). */
public final class AsoSearchCriteria {

    private final Long companyId;
    private final Long employeeId;
    private final ProfessionalConclusion conclusion;

    public AsoSearchCriteria(Long companyId, Long employeeId, ProfessionalConclusion conclusion) {
        this.companyId = companyId;
        this.employeeId = employeeId;
        this.conclusion = conclusion;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public ProfessionalConclusion getConclusion() {
        return conclusion;
    }
}
