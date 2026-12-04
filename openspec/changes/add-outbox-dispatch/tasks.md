# Tasks

Branch: `feature/outbox-dispatch` (from `feature/aso-issuance`, which it depends on). Commit at least once per task group, following Conventional Commits.

## 1. Decision and schema

- [x] 1.1 Write ADR-009 (EJB timer dispatcher with `SKIP LOCKED` claiming, lease and fencing) and point ADR-003's pending status to it
- [x] 1.2 Write `V6__outbox_dispatch.sql` (`next_attempt_at` backfilled, `claimed_until`, dispatch index, `s2220_receipt`); verify it applies after V1–V5 on an empty MySQL 8.4 and on a database with events

## 2. Application

- [x] 2.1 Implement `RetryPolicy`, the ports `OutboxDispatchStore`, `IntegrationEventPublisher` and `TargetSimulation`, `OutboxDispatcher` and `OutboxService` (list, summary, manual retry, target mode); verify with unit tests (backoff schedule, success, retry, terminal failure, runtime failure, fenced update, empty batch, retry only for failed)

## 3. Adapters

- [x] 3.1 Implement the JPA dispatch store (native `SKIP LOCKED` claim, conditional updates, list and summary) and the simulated S-2220 receiver; verify with `*IT` tests (claim and due time, concurrent claims disjoint, lease reclaim, fencing, idempotent receipt with duplicate count, manual retry)
- [x] 3.2 Add the `OutboxDispatchTimer` EJB; verify on the running stack that issued ASO events become `PROCESSED`

## 4. REST API

- [x] 4.1 Add `GET /api/outbox`, `GET /api/outbox/summary`, `POST /api/outbox/{eventId}/retry`, `GET`/`PUT /api/outbox/target` and the next attempt in the ASO event; verify with unit tests and an API script (UNAVAILABLE retries to FAILED, manual retry to PROCESSED, ACK_LOST with one duplicate, retry of a processed event rejected)
- [x] 4.2 Extend both smoke scripts (the ASO event reaches `PROCESSED`); verify both pass twice

## 5. Web console

- [ ] 5.1 Add the Integração page (summary, target mode and counters, event list with retry) with navigation, and live event status on the ASO page; verify with Vitest tests and through the console at 1366px and 375px

## 6. Integration and documentation

- [ ] 6.1 Update `CLAUDE.md` and other documentation for the dispatch rules and the target simulation; verify the documented commands
- [ ] 6.2 End-to-end verification from a clean clone (images rebuilt): console flow from ASO issuance to processed event, failure and manual retry, both smoke scripts, `./mvnw clean verify`, `npm test` and `openspec validate --strict`

## Workflow follow-up

- Owner review. Archive the earlier changes in order before this one, merge the features into `develop` in order and release.
