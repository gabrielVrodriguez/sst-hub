package com.ssthub.adapters.outbound.persistence;

import com.ssthub.application.common.ConflictException;

import javax.persistence.PersistenceException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Translates unique-constraint violations into {@link ConflictException}.
 *
 * <p>Repositories must wrap the whole write ({@code persist}/changes plus {@code flush}): with
 * {@code GenerationType.IDENTITY} Hibernate executes the INSERT inside {@code persist()} to obtain
 * the generated id, so a violation can surface there and not only at flush time.
 *
 * <p>The database constraint is the real uniqueness guarantee (it also covers concurrent requests
 * that both passed the service pre-check). Constraints are matched by their migration-defined
 * names. The driver message is never logged or exposed: it contains the duplicated value.
 */
final class ConstraintViolations {

    private static final Map<String, ConflictException> BY_CONSTRAINT = new LinkedHashMap<>();

    static {
        BY_CONSTRAINT.put("uk_company_cnpj",
                new ConflictException("cnpj", "Já existe uma empresa com este CNPJ."));
        BY_CONSTRAINT.put("uk_employee_company_cpf",
                new ConflictException("cpf", "Já existe um funcionário com este CPF nesta empresa."));
        BY_CONSTRAINT.put("uk_employee_company_registration",
                new ConflictException("registrationNumber", "Já existe um funcionário com esta matrícula nesta empresa."));
        BY_CONSTRAINT.put("uk_exam_open_per_type",
                new ConflictException("examType", "Este funcionário já tem um exame deste tipo em aberto."));
        BY_CONSTRAINT.put("uk_exam_clinic_reference",
                new ConflictException("clinicReference", "Este protocolo da clínica já está em uso em outro exame."));
        BY_CONSTRAINT.put("uk_aso_exam",
                new ConflictException("examId", "Este exame já tem um ASO emitido."));
    }

    private ConstraintViolations() {
    }

    static RuntimeException translate(PersistenceException error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLIntegrityConstraintViolationException && cause.getMessage() != null) {
                for (Map.Entry<String, ConflictException> entry : BY_CONSTRAINT.entrySet()) {
                    if (cause.getMessage().contains(entry.getKey())) {
                        ConflictException template = entry.getValue();
                        return new ConflictException(template.getField(), template.getMessage());
                    }
                }
            }
            if (cause.getCause() == cause) {
                break;
            }
        }
        return error;
    }
}
