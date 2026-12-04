package com.ssthub.application.exam;

import com.ssthub.domain.exam.ExamType;

import java.time.LocalDate;

/** Input for scheduling an exam. */
public final class ScheduleExamCommand {

    private final Long employeeId;
    private final ExamType type;
    private final LocalDate scheduledDate;
    private final String clinicReference;

    public ScheduleExamCommand(Long employeeId, ExamType type, LocalDate scheduledDate, String clinicReference) {
        this.employeeId = employeeId;
        this.type = type;
        this.scheduledDate = scheduledDate;
        this.clinicReference = clinicReference;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public ExamType getType() {
        return type;
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public String getClinicReference() {
        return clinicReference;
    }
}
