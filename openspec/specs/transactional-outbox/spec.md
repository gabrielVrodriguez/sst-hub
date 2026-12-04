# transactional-outbox Specification

## Purpose

Records integration events in the same database transaction as the business change that produces them, so downstream systems are informed of every committed change and of nothing that was rolled back.

## Requirements

### Requirement: Event recorded atomically with ASO issuance
Issuing an ASO SHALL record exactly one integration event of type `ASO_ISSUED` in the same transaction as the ASO. If either cannot be saved, neither SHALL be saved.

#### Scenario: Successful issuance
- **WHEN** an ASO is issued
- **THEN** one `ASO_ISSUED` event exists for that ASO with status `PENDING` and zero attempts

#### Scenario: Failure while recording the event
- **WHEN** recording the integration event fails during issuance
- **THEN** the issuance fails and no ASO exists for the exam

### Requirement: Event content
Each event SHALL have a unique event identifier, its type, the aggregate type and identifier, the creation time and a JSON payload with a schema version and the identifiers and conclusion of the ASO. The payload SHALL NOT contain names or document numbers.

#### Scenario: Event payload
- **WHEN** the event of an issued ASO is inspected
- **THEN** its payload is valid JSON with `schemaVersion`, `asoId`, `examId`, `employeeId`, `companyId`, `examType`, `conclusion` and `issuedAt`

### Requirement: Event status visible with the ASO
The ASO detail SHALL report the status, attempt count, next attempt time, last error and processing time of its integration event, as they change through dispatching.

#### Scenario: Event awaiting dispatch
- **WHEN** a user retrieves a newly issued ASO before it is dispatched
- **THEN** its event is reported with status `PENDING`

#### Scenario: Event dispatched
- **WHEN** a user retrieves an ASO whose event was delivered
- **THEN** its event is reported with status `PROCESSED`, its attempt count and processing time
