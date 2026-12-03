# Tasks

Branch: `feature/clinic-result-integration` (from `feature/exam-workflow`, which it depends on). Commit at least once per task group, following Conventional Commits.

## 1. Provider simulation

- [ ] 1.1 Add simulated references `SIM-<id>-FIT|UNFIT|PENDING|SLOW|INVALID` to the provider (deterministic results, 5s delay for SLOW, missing conclusion for INVALID, not-found for unknown outcomes) keeping the fixed catalog; verify with provider unit tests for every outcome

## 2. Schema and domain

- [ ] 2.1 Write `V4__create_exam_result_and_clinic_log.sql` (`exam_result` keyed by exam, `clinic_request_log`, CHECK constraints, index); verify it applies after V1–V3 on an empty MySQL 8.4
- [ ] 2.2 Implement `ProfessionalConclusion`, `ExamResult`, `OccupationalExam.complete` and the clinic reference rule for open exams; verify with domain unit tests (completion, reference mismatch, terminal status, history note)

## 3. Application

- [ ] 3.1 Define `ClinicResultGateway`, `ClinicResultLookup`, the clinic exceptions, the `ClinicRequestLog` port and `ExamResultService.requestResult` (no transaction around the call, version re-check in `ExamService.recordResult`, log in `REQUIRES_NEW`); verify with Mockito tests (precondition failures skip the gateway, every outcome logged, stale version rejected)

## 4. SOAP adapter

- [ ] 4.1 Implement `SoapClinicResultGateway` (mapping, validation, fault/timeout/transport translation) and add the JDK-internal timeout keys to the client factory; verify with tests against an in-process `javax.xml.ws.Endpoint` fake (success, pending, fault, slow, malformed)

## 5. Persistence

- [ ] 5.1 Persist the result with the exam, implement the clinic request log adapter and extend the exam detail read model; verify with `*IT` tests (result round trip, one result per exam, log order) and schema validation on deployment

## 6. REST API

- [ ] 6.1 Add `POST /api/exams/{id}/request-result`, the result and log in exam responses and the 422/503/502 mappers; verify with unit tests and on the running stack with an API script covering every outcome through simulated references
- [ ] 6.2 Extend both smoke scripts (FIT result completes the exam; SLOW returns 503 and leaves it pending); verify both pass twice

## 7. Web console

- [ ] 7.1 Add the request-result action, `ConclusionBadge`, the result panel and the clinic request log to the exam detail; verify with Vitest tests (each outcome message, completed exam shows the result) and through the console at 1366px and 375px

## 8. Integration and documentation

- [ ] 8.1 Update `CLAUDE.md` and other documentation for the new integration rules and simulated references; verify the documented commands
- [ ] 8.2 End-to-end verification from a clean clone (images rebuilt): console flow through result fetching (fit, pending, slow), both smoke scripts, `./mvnw clean verify`, `npm test` and `openspec validate --strict`

## Workflow follow-up

- Owner review. Archive `add-exam-workflow` before this change (the `exam-lifecycle` delta depends on it), merge both features into `develop` and release.
