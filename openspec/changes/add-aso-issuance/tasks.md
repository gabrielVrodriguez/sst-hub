# Tasks

Branch: `feature/aso-issuance` (from `feature/clinic-result-integration`, which it depends on). Commit at least once per task group, following Conventional Commits.

## 1. Schema and domain

- [x] 1.1 Write `V5__create_aso_and_outbox.sql` (`aso` with `uk_aso_exam`, FKs, CHECKs and list indexes; `outbox_event` with `uk_outbox_event_id`, JSON payload, status CHECK and `(status, id)` index); verify it applies after V1–V4 on an empty MySQL 8.4
- [x] 1.2 Implement `Aso.issue` (completed exam with result, snapshot) and `AsoIssued`; verify with domain unit tests

## 2. Application

- [x] 2.1 Define `AsoRepository`, the `Outbox` port and `OutboxEvent`, and implement `AsoService` (issue, get, search) with the ASO link in exam details; verify with Mockito tests (no save or event on invalid status or duplicate, save before append, payload content)

## 3. Persistence

- [x] 3.1 Implement the JPA ASO repository and outbox adapter (JSON-B payload, constraint translation) and add the test-scope JSON-B provider; verify with `*IT` tests (round trip, filters, duplicate, atomic rollback of ASO plus event, JSON payload)

## 4. REST API

- [x] 4.1 Add `POST /api/exams/{id}/aso`, `GET /api/asos/{id}`, `GET /api/asos` and `asoId` in exam responses; verify with unit tests and an API script on the running stack (issue, duplicate, not completed, unknown exam, filters)
- [x] 4.2 Extend both smoke scripts (issue an ASO for the completed exam, event `PENDING`); verify both pass twice

## 5. Web console

- [x] 5.1 Add the "Emitir ASO" action and ASO link on the exam detail, the ASO detail page with `EventStatusBadge`, the ASO list with filters and the navigation entry; verify with Vitest tests and through the console at 1366px and 375px

## 6. Integration and documentation

- [x] 6.1 Update `CLAUDE.md` and other documentation for the ASO and outbox rules; verify the documented commands
- [ ] 6.2 End-to-end verification from a clean clone (images rebuilt): console flow from scheduling to ASO, both smoke scripts, `./mvnw clean verify`, `npm test` and `openspec validate --strict`

## Workflow follow-up

- Owner review. Archive `add-exam-workflow` and `add-clinic-result-integration` before this change, merge the features into `develop` in order and release.
