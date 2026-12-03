# Design

## Context

- **M0** built the WSDL-first contract (`urn:ssthub:clinic:v1`), the provider with a synthetic catalog, and the backend's generated JAX-WS client with configurable endpoint and timeouts (`ClinicSoapClientFactory`), which is used so far only by the health probe.
- **M2** built the exam state machine with history and optimistic concurrency (client version plus `@Version`).

This change wires the clinic into the exam lifecycle. See proposal.md for scope and the specs for behavior.

## Goals / Non-Goals

**Goals:**
- An anti-corruption boundary: SOAP types and failures never reach the domain or the application layer.
- No database transaction or pooled connection held while waiting for the clinic.
- Every clinic request traceable, including failed ones, without personal data.
- Every outcome reproducible on demand for demos and tests.

**Non-Goals:**
- Automatic polling, retry with backoff, circuit breakers or the Outbox (M4/M5).

## Decisions

### D1 — Domain: `ExamResult` and `complete`
- `ExamResult` (`domain.exam`) is a value object: `externalReference`, `ProfessionalConclusion` (`FIT`/`UNFIT`, with pt-BR labels "Apto"/"Inapto"), `resultAt` (`Instant`) and `professionalId`, all required.
- `OccupationalExam.complete(result, now)` requires `RESULT_PENDING` and that the result's reference matches the exam's clinic reference. It sets `COMPLETED`, keeps the result and records a history entry naming the conclusion. `COMPLETED` is terminal, so a second result raises `InvalidStateTransitionException`.
- `assignClinicReference` is allowed while the exam is open (`SCHEDULED` or `RESULT_PENDING`).
- The domain never computes aptitude; it stores what the clinic returned (Blueprint §7.3).

### D2 — Application: port and orchestration outside the transaction
- Port `ClinicResultGateway.fetchResult(reference)` returns `ClinicResultLookup` (`COMPLETED` with an `ExamResult`, or `PENDING`) or throws application exceptions: `ClinicReferenceNotFoundException`, `ClinicUnavailableException`, `ClinicInvalidResponseException`.
- `ExamResultService.requestResult(examId, version)` is `@Transactional(NOT_SUPPORTED)`. In order, it:
  1. loads the exam (no transaction) and checks status, clinic reference and version, so invalid requests never reach the clinic;
  2. calls the gateway, measuring the duration;
  3. on `COMPLETED`, calls `ExamService.recordResult(examId, version, result)`, a separate bean in its own JTA transaction that reloads the exam, re-checks the version, completes it and saves;
  4. in all cases, including failures, writes the log entry through `ClinicRequestLog.record(...)`, a separate bean with `@Transactional(REQUIRES_NEW)`, then returns the outcome or rethrows.
- **Why outside the transaction:** a SOAP call can take seconds. Holding a JTA transaction (and a pooled connection) during it wastes pool capacity and stretches lock windows. The version check in step 3 prevents lost updates if the exam changed during the call (spec "Changes during the clinic request").
- **Why `REQUIRES_NEW` for the log:** the log must survive failures. Failed requests are exactly the ones worth tracing, and an exception in the main flow must not roll back the trace.
- Interceptors only apply across beans (CDI proxies), so `recordResult` and the log live in other beans than the orchestrator. Self-invocation would silently ignore the annotations.

### D3 — SOAP adapter: `SoapClinicResultGateway` (anti-corruption layer)
- It uses `ClinicSoapClientFactory` (endpoint plus connect/read timeouts of 2s) and creates the port lazily, as the health probe does.
- Translations:

  | Clinic answer | Becomes |
  |---|---|
  | SOAP fault `ClinicReferenceNotFound` | `ClinicReferenceNotFoundException` |
  | transport errors and timeouts (`WebServiceException` with `ConnectException`, `SocketTimeoutException` and the like) | `ClinicUnavailableException` |
  | answers failing validation (reference mismatch, unknown status, `COMPLETED` without conclusion, time or professional; any unexpected SOAP fault) | `ClinicInvalidResponseException` |
  | `PENDING` | a pending lookup |
  | a valid `COMPLETED` | an `ExamResult` |

- Exception messages never carry hosts or SOAP payloads. Logs carry the exam id and the outcome only.
- The JDK's built-in JAX-WS RI (used in unit tests) reads different timeout keys (`com.sun.xml.internal.ws.*`), so the factory sets those too. CXF (WildFly), the RI and the JDK-internal RI are then all covered.

### D4 — Provider: simulated references
- `SIM-<id>-<OUTCOME>` (case-insensitive) is answered deterministically:
  - `FIT` and `UNFIT`: a completed result with professional id `PRF-SIM-<id>` and the result time truncated to minutes;
  - `PENDING`: a pending result;
  - `SLOW`: the answer arrives after 5 seconds;
  - `INVALID`: a completed result without conclusion.
- The fixed catalog (`CLN-1001..1003`) keeps its behavior. Unknown simulated outcomes raise the not-found fault.
- Live demos can show every outcome: "agendar com `SIM-0001-FIT`" and so on.

### D5 — Persistence: migration V4
- `exam_result`:
  - `exam_id` as both PK and FK, which keeps one result per exam at the schema level;
  - `conclusion` with a CHECK;
  - `result_at TIMESTAMP(3)`, `professional_id`, `external_reference`;
  - `received_at`.
- `clinic_request_log`: `id`, `exam_id` (FK), `requested_at`, `outcome` (CHECK), `duration_ms`, `summary` (≤255), indexed by `(exam_id, id)`.
- The exam repository saves the result in the same transaction as the exam. A dedicated JPA adapter implements the log port. The exam detail read model includes the result and the 10 most recent log entries.

### D6 — REST
- `POST /api/exams/{id}/request-result` `{version}` returns `{outcome: COMPLETED|PENDING, exam}`. A `PENDING` outcome is HTTP 200 (the request succeeded; the answer is "not yet").
- New mappers:
  - `ClinicReferenceNotFoundException` → 422 `CLINIC_REFERENCE_NOT_FOUND`;
  - `ClinicUnavailableException` → 503 `CLINIC_UNAVAILABLE`;
  - `ClinicInvalidResponseException` → 502 `CLINIC_INVALID_RESPONSE`.
- The exam response gains `result` and `clinicRequests`.

### D7 — Frontend
- In `RESULT_PENDING`, the exam detail page shows "Buscar resultado na clínica" (disabled without a clinic reference, with a hint). The outcome becomes a toast: success, info for pending, error for failures. The page then refetches, so the log appears.
- `ConclusionBadge` (Apto with a check, Inapto with an x) and a "Resultado" panel are shown for completed exams. A "Consultas à clínica" list shows time, outcome and duration.
- The clinic reference editor stays available in `RESULT_PENDING`.

### D8 — Tests
- **Domain:** `complete` (status, reference match, terminal, history).
- **Orchestration (Mockito):** invalid requests do not call the gateway, each outcome is logged including failures, and the stale version is rejected.
- **SOAP adapter:** a backend test publishes a fake endpoint implementing the generated `ClinicResultPortType` with `javax.xml.ws.Endpoint` on a free local port. The real HTTP round trip covers fault mapping, timeout (a slow fake), malformed answers and success. This is a real network boundary without WildFly.
- **Persistence IT:** result storage and one result per exam, and log ordering.
- **Smoke:** schedule with `SIM-<run>-FIT`, mark performed, request the result and check `COMPLETED`/`FIT`, plus a `SIM-…-SLOW` request returning 503 without changing the exam.

## Risks / Trade-offs

- [Two transactions instead of one] Between fetching and recording, the exam can change. → The version check rejects the stale result (409), and the log keeps the trace.
- [The JDK built-in JAX-WS endpoint differs from CXF] → It is used only to exercise the client adapter; the deployed stack (smoke tests) covers CXF end to end.
- [A slow clinic still costs 2s per attempt] → Bounded by the read timeout; circuit breaking is out of scope.
- [Archive order] → The `exam-lifecycle` delta modifies a requirement added by `add-exam-workflow`, so that change must be archived first.

## Migration Plan

Additive: V4 creates two tables. Rollback in development is `docker compose down -v`.
