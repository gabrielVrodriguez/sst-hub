-- Occupational exams and their status history.
--
-- open_exam_key: MySQL has no partial unique indexes, but unique indexes accept many NULLs.
-- The stored generated column is "<employee>:<type>" while the exam is open (SCHEDULED or
-- RESULT_PENDING) and NULL afterwards, so uk_exam_open_per_type allows at most one open exam
-- per employee and type, even under concurrent requests.
CREATE TABLE occupational_exam (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    employee_id         BIGINT       NOT NULL,
    exam_type           VARCHAR(20)  NOT NULL,
    scheduled_date      DATE         NOT NULL,
    status              VARCHAR(20)  NOT NULL,
    clinic_reference    VARCHAR(30)  NULL,
    cancellation_reason VARCHAR(500) NULL,
    version             INT          NOT NULL DEFAULT 0,
    created_at          TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at          TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    open_exam_key       VARCHAR(45)  GENERATED ALWAYS AS (
        CASE WHEN status IN ('SCHEDULED', 'RESULT_PENDING') THEN CONCAT(employee_id, ':', exam_type) END
    ) STORED,
    CONSTRAINT pk_occupational_exam PRIMARY KEY (id),
    CONSTRAINT fk_exam_employee FOREIGN KEY (employee_id) REFERENCES employee (id),
    CONSTRAINT uk_exam_open_per_type UNIQUE (open_exam_key),
    CONSTRAINT uk_exam_clinic_reference UNIQUE (clinic_reference),
    CONSTRAINT ck_exam_status CHECK (status IN ('SCHEDULED', 'RESULT_PENDING', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT ck_exam_type CHECK (exam_type IN ('ADMISSION', 'PERIODIC', 'RETURN_TO_WORK', 'RISK_CHANGE', 'DISMISSAL'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE INDEX ix_exam_employee_date ON occupational_exam (employee_id, scheduled_date);
CREATE INDEX ix_exam_status_date ON occupational_exam (status, scheduled_date);

-- Audit trail of status changes (scheduling, transitions, reschedules), in insertion order.
CREATE TABLE exam_status_history (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    exam_id     BIGINT       NOT NULL,
    from_status VARCHAR(20)  NULL,
    to_status   VARCHAR(20)  NOT NULL,
    changed_at  TIMESTAMP(3) NOT NULL,
    note        VARCHAR(500) NULL,
    CONSTRAINT pk_exam_status_history PRIMARY KEY (id),
    CONSTRAINT fk_history_exam FOREIGN KEY (exam_id) REFERENCES occupational_exam (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE INDEX ix_history_exam ON exam_status_history (exam_id, id);
