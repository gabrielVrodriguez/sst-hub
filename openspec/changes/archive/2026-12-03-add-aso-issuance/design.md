# Design

## Context

- M3 completes exams with the clinic's result (`ExamResult`: conclusion, result time, professional identifier, external reference).
- ADR-003 accepted the Transactional Outbox for ASO issuance; the dispatcher mechanism is decided in M5.
- This change issues ASOs and records their integration event.

## Goals / Non-Goals

**Goals:**
- ASO and integration event persisted atomically (one JTA transaction).
- One ASO per exam, guaranteed by the database even under concurrent requests.
- An issued ASO is immutable and self-contained (snapshot).

**Non-Goals:**
- Event delivery (M5), ASO cancellation, PDF, signature, official eSocial layout.

## Decisions

### D1 — Domain: `Aso` as its own aggregate
- `com.ssthub.domain.aso.Aso.issue(exam, employee, company, now)`:
  - requires the exam to be `COMPLETED` with a result, else `InvalidStateTransitionException` ("Não é possível emitir o ASO de um exame com status …", 409);
  - copies the attested data into the ASO (snapshot): employee name, job title and department, company legal name and CNPJ, exam type, exam date, conclusion, result time, professional identifier and clinic reference.
- The exam aggregate does not change: issuing an ASO is not an exam transition, so no exam version is required and the exam history stays about the exam.
- **Why a snapshot:** an ASO attests a situation at a point in time. If the employee changes job title later, the issued document must not change. The cost is a few duplicated columns.
- `AsoIssued` (domain event) carries the identifiers and the conclusion, never personal data beyond ids.

### D2 — Application: one transaction, two ports
- `AsoService.issue(examId)` is `@Transactional` (REQUIRED). In order, it:
  1. loads the exam, employee and company (404 when the exam does not exist);
  2. pre-checks `AsoRepository.existsForExam` (409 `CONFLICT` on `examId`);
  3. builds the ASO in the domain;
  4. saves it (`AsoRepository.save`, which returns the generated id);
  5. appends `OutboxEvent.of(AsoIssued)` through the `Outbox` port.
- Both adapters use the same JTA-managed persistence context, so a failure in step 5 rolls back step 4, and a failure at commit rolls back both.
- `OutboxEvent` (application): `eventId` (random UUID, generated when the event is created), `eventType` `ASO_ISSUED`, `aggregateType` `ASO`, `aggregateId`, `occurredAt` and a payload map (`schemaVersion`, `asoId`, `examId`, `employeeId`, `companyId`, `examType`, `conclusion`, `issuedAt`).
- **Why not publish after commit:** the database commit and a remote publish cannot be one atomic operation (ADR-003). A crash between them loses the event, and publishing first can announce an ASO that is then rolled back.

### D3 — Persistence: migration V5
- `aso`:
  - FKs to exam, employee and company;
  - `uk_aso_exam` (UNIQUE `exam_id`), which is the duplicate guarantee, translated to `ConflictException` like the other named constraints;
  - CHECKs on conclusion and exam type;
  - indexes by company and employee for the list.
- `outbox_event`:
  - `event_id CHAR(36)` with `uk_outbox_event_id`;
  - `event_type`, `aggregate_type`, `aggregate_id`;
  - `payload JSON`, so MySQL rejects malformed JSON;
  - `status` with a CHECK over `PENDING|PROCESSING|PROCESSED|FAILED`;
  - `attempts`, `last_error`, `created_at`, `processed_at`;
  - index `(status, id)` for the M5 dispatcher.
- The JPA outbox adapter serializes the payload with JSON-B (Yasson in WildFly). Hibernate validation accepts the `json` column through `columnDefinition`.

### D4 — REST
- `POST /api/exams/{id}/aso` (no body) returns 201 with `Location` and the ASO.
- `GET /api/asos/{id}` returns the ASO with `event {eventId, eventType, status, attempts}`.
- `GET /api/asos` takes `companyId`, `employeeId`, `conclusion`, `page` and `size`, newest first.
- The exam response gains `asoId` (null until issued). Errors: 404 for an unknown exam, 409 `INVALID_STATE_TRANSITION` for an exam that is not completed, and 409 `CONFLICT` (`examId`) for a duplicate.

### D5 — Frontend
- Exam detail: when the exam is completed, "Emitir ASO" opens a confirmation dialog and then navigates to the ASO. Once the ASO exists, "Ver ASO" links to it.
- ASO detail: a document-like layout with the sections Empregador, Trabalhador, Exame and Conclusão, followed by issuance data and the integration event with `EventStatusBadge` (text plus icon).
- ASO list (`/asos`, navigation "ASOs"):
  - filters: company (server-search combobox) and conclusion (`NativeSelect`);
  - a table on desktop, compact cards on mobile, following the existing list pattern.

### D6 — Tests
- **Domain:** issuance rules and snapshot.
- **Application (Mockito):** an invalid status or duplicate saves nothing and appends no event; success saves first, then appends an event referencing the new id; payload content.
- **ITs (MySQL):**
  - round trip and filters;
  - `uk_aso_exam` → `ConflictException`;
  - atomicity: inside one transaction, the ASO saves and the event append fails, the transaction rolls back, and neither row exists;
  - the payload is stored as valid JSON and read back.
- **API script and smoke:** issue after a FIT result (201, event `PENDING`), duplicate (409) and an exam that is not completed (409).

## Risks / Trade-offs

- [Snapshot duplication] → Accepted: correctness of an issued document outweighs normalization.
- [Events accumulate as `PENDING` until M5] → Expected; M5 adds the dispatcher.
- [JSON column and Hibernate validation] → Covered by `columnDefinition` and the deployment schema validation.

## Migration Plan

Additive: V5 creates two tables. Rollback in development is `docker compose down -v`.
