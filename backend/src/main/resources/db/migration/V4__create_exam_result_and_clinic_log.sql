-- Clinic result of a completed exam. exam_id is both primary and foreign key: at most one result
-- per exam, enforced by the schema.
CREATE TABLE exam_result (
    exam_id            BIGINT       NOT NULL,
    external_reference VARCHAR(30)  NOT NULL,
    conclusion         VARCHAR(10)  NOT NULL,
    result_at          TIMESTAMP(3) NOT NULL,
    professional_id    VARCHAR(40)  NOT NULL,
    received_at        TIMESTAMP(3) NOT NULL,
    CONSTRAINT pk_exam_result PRIMARY KEY (exam_id),
    CONSTRAINT fk_result_exam FOREIGN KEY (exam_id) REFERENCES occupational_exam (id),
    CONSTRAINT ck_result_conclusion CHECK (conclusion IN ('FIT', 'UNFIT'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- Every request made to the clinic for an exam, including failed ones (written in its own
-- transaction). The summary never contains personal data.
CREATE TABLE clinic_request_log (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    exam_id      BIGINT       NOT NULL,
    requested_at TIMESTAMP(3) NOT NULL,
    outcome      VARCHAR(20)  NOT NULL,
    duration_ms  INT          NOT NULL,
    summary      VARCHAR(255) NULL,
    CONSTRAINT pk_clinic_request_log PRIMARY KEY (id),
    CONSTRAINT fk_clinic_log_exam FOREIGN KEY (exam_id) REFERENCES occupational_exam (id),
    CONSTRAINT ck_clinic_log_outcome CHECK (outcome IN ('COMPLETED', 'PENDING', 'NOT_FOUND', 'UNAVAILABLE', 'INVALID_RESPONSE'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE INDEX ix_clinic_log_exam ON clinic_request_log (exam_id, id);
