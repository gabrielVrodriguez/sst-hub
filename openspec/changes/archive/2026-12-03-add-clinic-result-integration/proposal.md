# Proposal

## Why

Exams awaiting a result (M2) can only be completed with the clinic's result, which in this domain comes from an external legacy system over SOAP. This change connects the business flow to that integration: fetch the result by the exam's clinic reference, validate it, record it and complete the exam. Integration failures (unavailable clinic, timeouts, unknown references, malformed answers) must never complete an exam by mistake and must remain traceable (Blueprint §6 UC-04 and UC-05, §10.1; ADR-004; roadmap milestone M3). It is also the prerequisite for ASO issuance (M4), which requires a completed exam with a professional conclusion.

## What Changes

- An exam action "request result from the clinic" for exams awaiting their result:
  - a completed result is validated, recorded (conclusion `FIT`/`UNFIT`, result time, synthetic professional identifier, external reference) and completes the exam;
  - a pending result leaves the exam unchanged;
  - an unknown reference, an unavailable or slow clinic and an invalid answer are reported with dedicated errors, and the exam is not changed.
- A clinic request log per exam (time, outcome, duration, safe summary), kept even when the request fails, without personal data.
- The SOAP call runs outside any database transaction. The result is recorded afterwards in its own transaction, which re-checks the exam version.
- `COMPLETED` becomes reachable only through a recorded result. A completed exam cannot receive another result.
- The clinic reference can also be set while the exam awaits its result, because clinics usually issue the protocol at the visit.
- The mock clinic gains deterministic simulated references (`SIM-<id>-FIT`, `-UNFIT`, `-PENDING`, `-SLOW`, `-INVALID`) to exercise every outcome on demand, in addition to the fixed catalog.
- Web console: a "Buscar resultado na clínica" action, the result panel and the clinic request log on the exam detail page, and the result shown in exam lists through the status.

## Capabilities

### New Capabilities
- `clinic-result-integration`: requesting results from the clinic for an exam, validating and recording them, error handling and the clinic request log.

### Modified Capabilities
- `exam-lifecycle`: completion through a recorded result, and the clinic reference editable while the exam is open. This change depends on `add-exam-workflow` being archived first.
- `clinic-result-service`: deterministic simulated references for every outcome.
- `api-conventions`: error codes for clinic integration failures.

## Non-goals

- ASO issuance (M4), automatic polling or scheduled fetching of results, and push notifications from the clinic.
- Retries inside a single request: the user retries explicitly, and every attempt is logged.
- Real clinic integrations or real medical data.

## Impact

- Provider: simulated references in the synthetic catalog and a deliberate delay for `-SLOW`.
- Backend:
  - domain `ExamResult`, `ProfessionalConclusion` and `OccupationalExam.complete`;
  - the application port `ClinicResultGateway` and the `ExamResultService` orchestration;
  - the SOAP adapter `SoapClinicResultGateway`, with mapping, validation and failure translation;
  - persistence of the result and the request log, through migration V4;
  - REST action and DTOs, and new error mappers.
- Tests: domain, orchestration (transaction boundaries and logging), SOAP adapter tests against an in-process JAX-WS endpoint (real HTTP: faults, timeouts, malformed answers), persistence ITs and smoke tests.
- Frontend: exam detail result panel, request action and request log.
