-- ASO (Atestado de Saúde Ocupacional): at most one per exam (uk_aso_exam). The document keeps a
-- snapshot of the attested data, so later registry changes never alter an issued ASO.
CREATE TABLE aso (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    exam_id            BIGINT       NOT NULL,
    employee_id        BIGINT       NOT NULL,
    company_id         BIGINT       NOT NULL,
    exam_type          VARCHAR(20)  NOT NULL,
    exam_date          DATE         NOT NULL,
    conclusion         VARCHAR(10)  NOT NULL,
    result_at          TIMESTAMP(3) NOT NULL,
    professional_id    VARCHAR(40)  NOT NULL,
    clinic_reference   VARCHAR(30)  NOT NULL,
    employee_name      VARCHAR(150) NOT NULL,
    job_title          VARCHAR(100) NOT NULL,
    department         VARCHAR(100) NOT NULL,
    company_legal_name VARCHAR(150) NOT NULL,
    company_cnpj       CHAR(14)     NOT NULL,
    issued_at          TIMESTAMP(3) NOT NULL,
    CONSTRAINT pk_aso PRIMARY KEY (id),
    CONSTRAINT uk_aso_exam UNIQUE (exam_id),
    CONSTRAINT fk_aso_exam FOREIGN KEY (exam_id) REFERENCES occupational_exam (id),
    CONSTRAINT fk_aso_employee FOREIGN KEY (employee_id) REFERENCES employee (id),
    CONSTRAINT fk_aso_company FOREIGN KEY (company_id) REFERENCES company (id),
    CONSTRAINT ck_aso_conclusion CHECK (conclusion IN ('FIT', 'UNFIT')),
    CONSTRAINT ck_aso_exam_type CHECK (exam_type IN ('ADMISSION', 'PERIODIC', 'RETURN_TO_WORK', 'RISK_CHANGE', 'DISMISSAL'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE INDEX ix_aso_company ON aso (company_id, id);
CREATE INDEX ix_aso_employee ON aso (employee_id, id);

-- Transactional Outbox (ADR-003): integration events written in the same transaction as the
-- business change and delivered later by a dispatcher. The JSON type rejects malformed payloads.
CREATE TABLE outbox_event (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    event_id       CHAR(36)     NOT NULL,
    event_type     VARCHAR(60)  NOT NULL,
    aggregate_type VARCHAR(40)  NOT NULL,
    aggregate_id   BIGINT       NOT NULL,
    payload        JSON         NOT NULL,
    status         VARCHAR(12)  NOT NULL,
    attempts       INT          NOT NULL DEFAULT 0,
    last_error     VARCHAR(255) NULL,
    created_at     TIMESTAMP(3) NOT NULL,
    processed_at   TIMESTAMP(3) NULL,
    CONSTRAINT pk_outbox_event PRIMARY KEY (id),
    CONSTRAINT uk_outbox_event_id UNIQUE (event_id),
    CONSTRAINT ck_outbox_status CHECK (status IN ('PENDING', 'PROCESSING', 'PROCESSED', 'FAILED')),
    CONSTRAINT ck_outbox_attempts CHECK (attempts >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE INDEX ix_outbox_status ON outbox_event (status, id);
CREATE INDEX ix_outbox_aggregate ON outbox_event (aggregate_type, aggregate_id);
