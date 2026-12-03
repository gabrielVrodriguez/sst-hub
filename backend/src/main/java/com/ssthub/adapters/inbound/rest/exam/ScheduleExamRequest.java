package com.ssthub.adapters.inbound.rest.exam;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDate;

/** Body of POST /api/exams. {@code examType} is a code such as {@code PERIODIC}. */
public class ScheduleExamRequest {

    @NotNull(message = "Funcionário é obrigatório.")
    private Long employeeId;

    @NotBlank(message = "Tipo de exame é obrigatório.")
    private String examType;

    @NotNull(message = "Data do exame é obrigatória.")
    private LocalDate scheduledDate;

    @Size(max = 30, message = "Protocolo da clínica deve ter no máximo 30 caracteres.")
    private String clinicReference;

    public Long getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
    }

    public String getExamType() {
        return examType;
    }

    public void setExamType(String examType) {
        this.examType = examType;
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public void setScheduledDate(LocalDate scheduledDate) {
        this.scheduledDate = scheduledDate;
    }

    public String getClinicReference() {
        return clinicReference;
    }

    public void setClinicReference(String clinicReference) {
        this.clinicReference = clinicReference;
    }
}
