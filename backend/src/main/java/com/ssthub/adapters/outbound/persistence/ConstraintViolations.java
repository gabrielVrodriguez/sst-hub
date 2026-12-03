package com.ssthub.adapters.outbound.persistence;

import com.ssthub.application.common.ConflictException;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Flushes pending changes and translates unique-constraint violations into {@link ConflictException}.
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
    }

    private ConstraintViolations() {
    }

    static void flush(EntityManager entityManager) {
        try {
            entityManager.flush();
        } catch (PersistenceException e) {
            throw translate(e);
        }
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
