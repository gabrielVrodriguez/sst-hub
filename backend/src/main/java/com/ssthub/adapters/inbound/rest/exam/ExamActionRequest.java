package com.ssthub.adapters.inbound.rest.exam;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Body of the exam actions. Every action carries the {@code version} the client loaded (optimistic
 * concurrency); the other fields are used by the actions that need them.
 */
public class ExamActionRequest {

    /** Validation group: reschedule needs a date. */
    public interface Reschedule {
    }

    /** Validation group: cancellation needs a reason. */
    public interface Cancel {
    }

    @NotNull(message = "A versão do exame é obrigatória.")
    private Integer version;

    @NotNull(groups = Reschedule.class, message = "Data do exame é obrigatória.")
    private LocalDate scheduledDate;

    @NotNull(groups = Cancel.class, message = "Motivo do cancelamento é obrigatório.")
    @Size(max = 500, message = "Motivo do cancelamento deve ter no máximo 500 caracteres.")
    private String reason;

    @Size(max = 30, message = "Protocolo da clínica deve ter no máximo 30 caracteres.")
    private String clinicReference;

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public void setScheduledDate(LocalDate scheduledDate) {
        this.scheduledDate = scheduledDate;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public String getClinicReference() {
        return clinicReference;
    }

    public void setClinicReference(String clinicReference) {
        this.clinicReference = clinicReference;
    }
}
