# Proposal

## Why

A completed exam with the clinic's professional conclusion is the input for the ASO (Atestado de Saúde Ocupacional), the document that closes the occupational-health workflow and that downstream systems (for example a simulated eSocial S-2220 submission) must learn about. Issuing it must be safe: one ASO per exam, and the downstream notification must never be lost or emitted for an ASO that was not saved (Blueprint §6 UC-06, §7, §10.2; ADR-003; roadmap milestone M4).

## What Changes

- ASO issuance for completed exams:
  - only `COMPLETED` exams with a recorded result can receive an ASO;
  - at most one ASO per exam, enforced by the database and pre-checked for a precise message;
  - the ASO keeps a snapshot of the data it attests (employee, job title, company, exam type and date, conclusion, result time, professional identifier, clinic reference), so later registry changes do not alter an issued document.
- A Transactional Outbox: issuing an ASO writes an `ASO_ISSUED` integration event (unique event id, type, aggregate, synthetic JSON payload, status `PENDING`, attempt count) in the same JTA transaction as the ASO. Either both are saved or neither is.
- REST: `POST /api/exams/{id}/aso`, `GET /api/asos/{id}`, `GET /api/asos` (filters and pagination). Exam details link to their ASO, and ASO details show their integration event status.
- Web console: "Emitir ASO" on completed exams, an ASO detail page laid out as a document, and an ASO list with filters.

## Capabilities

### New Capabilities
- `aso-issuance`: issuing, retrieving and listing ASOs, with their rules and screens.
- `transactional-outbox`: recording integration events atomically with the business change that produces them.

### Modified Capabilities
- None. The exam detail gains a link to its ASO as part of `aso-issuance`.

## Non-goals

- Dispatching events, retries, idempotent consumption and the Outbox screen (M5).
- ASO cancellation or reissue, PDF generation, digital signature, occupational risks, and the official eSocial layout or transmission (Blueprint §5.4, §10.3).

## Impact

- Backend:
  - domain `Aso` and `AsoIssued`;
  - application `AsoService`, ports `AsoRepository` and `Outbox`;
  - JPA adapters with JSON-B payload serialization;
  - migration V5 (`aso`, `outbox_event`);
  - REST resources and DTOs.
- Tests: domain rules, Mockito use-case tests (no outbox event without an ASO), MySQL ITs (uniqueness, atomic rollback of ASO plus event, payload stored as JSON), API script and smoke steps.
- Frontend: ASO pages, exam detail action, navigation entry.
- Test dependencies: Yasson and the JSON-P implementation (the JSON-B provider WildFly ships), test scope only, to serialize payloads in persistence ITs.
