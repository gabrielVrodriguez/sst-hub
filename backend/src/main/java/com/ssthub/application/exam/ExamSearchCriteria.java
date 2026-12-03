package com.ssthub.application.exam;

import com.ssthub.domain.exam.ExamStatus;
import com.ssthub.domain.exam.ExamType;

/** Optional exam filters; null means "any". */
public final class ExamSearchCriteria {

    private final Long employeeId;
    private final Long companyId;
    private final ExamStatus status;
    private final ExamType type;

    public ExamSearchCriteria(Long employeeId, Long companyId, ExamStatus status, ExamType type) {
        this.employeeId = employeeId;
        this.companyId = companyId;
        this.status = status;
        this.type = type;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public Long getCompanyId() {
        return companyId;
    }

    public ExamStatus getStatus() {
        return status;
    }

    public ExamType getType() {
        return type;
    }
}
