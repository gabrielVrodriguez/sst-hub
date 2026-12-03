-- Employees of a company. cpf: 11 digits, unique per company (the same person may work for two companies).
-- registration_number is optional; MySQL unique indexes allow several NULLs.
CREATE TABLE employee (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    company_id          BIGINT       NOT NULL,
    full_name           VARCHAR(150) NOT NULL,
    cpf                 CHAR(11)     NOT NULL,
    birth_date          DATE         NOT NULL,
    admission_date      DATE         NOT NULL,
    job_title           VARCHAR(100) NOT NULL,
    department          VARCHAR(100) NOT NULL,
    registration_number VARCHAR(30)  NULL,
    created_at          TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at          TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_employee PRIMARY KEY (id),
    CONSTRAINT fk_employee_company FOREIGN KEY (company_id) REFERENCES company (id),
    CONSTRAINT uk_employee_company_cpf UNIQUE (company_id, cpf),
    CONSTRAINT uk_employee_company_registration UNIQUE (company_id, registration_number)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE INDEX ix_employee_company_name ON employee (company_id, full_name);
CREATE INDEX ix_employee_full_name ON employee (full_name);
