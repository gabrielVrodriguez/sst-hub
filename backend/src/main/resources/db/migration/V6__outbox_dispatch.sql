-- Outbox dispatch (ADR-009): when an event is next due, and until when a claim (lease) holds it.
ALTER TABLE outbox_event
    ADD COLUMN next_attempt_at TIMESTAMP(3) NULL AFTER attempts,
    ADD COLUMN claimed_until   TIMESTAMP(3) NULL AFTER next_attempt_at;

UPDATE outbox_event SET next_attempt_at = created_at WHERE next_attempt_at IS NULL;

ALTER TABLE outbox_event MODIFY COLUMN next_attempt_at TIMESTAMP(3) NOT NULL;

DROP INDEX ix_outbox_status ON outbox_event;
CREATE INDEX ix_outbox_dispatch ON outbox_event (status, next_attempt_at, id);

-- Simulated S-2220 receiver (an integrated system that shares the database for simplicity).
-- event_id as primary key makes the receiver an idempotent consumer: one receipt per event,
-- repeated deliveries only increment duplicate_deliveries.
CREATE TABLE s2220_receipt (
    event_id             CHAR(36)     NOT NULL,
    event_type           VARCHAR(60)  NOT NULL,
    aggregate_id         BIGINT       NOT NULL,
    received_at          TIMESTAMP(3) NOT NULL,
    duplicate_deliveries INT          NOT NULL DEFAULT 0,
    CONSTRAINT pk_s2220_receipt PRIMARY KEY (event_id),
    CONSTRAINT ck_s2220_duplicates CHECK (duplicate_deliveries >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
