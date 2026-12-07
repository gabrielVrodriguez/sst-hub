# ADR-003 — Transactional Outbox and local dispatch

- **Status:** Accepted. The dispatcher mechanism, pending when this ADR was written, is decided in [ADR-009](ADR-009-outbox-dispatcher.md).
- **Date:** 2026-12-02

## Context

Issuing an ASO must persist the ASO and the corresponding integration event atomically. A direct publish after database commit can fail and leave downstream systems unaware of a completed business operation.

## Decision

Use the Transactional Outbox pattern. The ASO and an Outbox record are inserted in the same JTA transaction. A separate dispatcher reads pending records and delivers them to a local event sink in the first release.

The first release will not require AWS SQS/SNS. The outbound publishing boundary should permit a future SQS adapter without changing domain rules.

The dispatcher implementation is not finalized. A container-managed EJB Timer (`@Schedule`) is the leading candidate and must be validated in a foundation spike for transaction behavior, safe work claiming, concurrency, shutdown behavior and bounded retries.

## Required behavior

- Unique event identifier.
- Explicit status and attempt count.
- Bounded retry policy and last-error summary.
- Idempotent processing, including duplicate attempts.
- Safe claiming so concurrent dispatcher executions do not process the same event simultaneously.
- Atomic ASO plus Outbox persistence.

## Consequences

- Tests must cover atomic persistence, retry behavior and idempotency.
- At-least-once delivery is assumed; exactly-once delivery is not promised.
- A future broker adapter remains an extension, not a first-release dependency.

## Alternatives considered

- Direct synchronous publish in the ASO request: rejected because database and remote delivery cannot be made one atomic transaction.
- Real AWS SQS in the first release: deferred to keep infrastructure and credentials out of the focused prototype.
