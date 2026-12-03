# Proposal

## Why

M4 records an `ASO_ISSUED` integration event atomically with each ASO, but nothing delivers it yet. Downstream systems (here a simulated eSocial S-2220 receiver) must eventually receive every event, even when they are temporarily unavailable, without duplicate business effects when an event is delivered more than once, and without two dispatcher executions processing the same event at the same time (Blueprint §6 UC-07, §7.2, §10.2; ADR-003; roadmap milestone M5). ADR-003 left the dispatcher mechanism to be decided; this change decides it.

## What Changes

- An outbox dispatcher that periodically:
  - claims due events safely (short transaction, `SELECT … FOR UPDATE SKIP LOCKED`, a lease that lets a crashed execution's events be reclaimed);
  - delivers them through a publishing port;
  - marks each one `PROCESSED`, or schedules a retry with exponential backoff;
  - after the maximum number of attempts, marks the event `FAILED` with the last error; it stays visible and is never discarded.
- Fencing: state changes after delivery only apply if the event is still in the attempt that was claimed, so a stale execution cannot overwrite newer state.
- A simulated S-2220 receiver behind the port. It is an idempotent consumer: it records each event id once and counts duplicate deliveries instead of repeating the effect. Its simulation modes are:
  - normal;
  - unavailable (every delivery fails);
  - acknowledgement lost (the first delivery is processed but reported as failed, which causes a duplicate).
- Manual retry of `FAILED` events.
- REST:
  - `GET /api/outbox` (filters, pagination) and `GET /api/outbox/summary`;
  - `POST /api/outbox/{eventId}/retry`;
  - `GET`/`PUT /api/outbox/target` for the receiver's mode and counters.
- Web console: an "Integração" page (summary by status, event list with attempts, next attempt and last error, retry action, receiver mode and counters), plus a live event status on the ASO page.
- ADR-009 records the dispatcher decision (EJB timer plus `SKIP LOCKED` claiming), and ADR-003 now points to it.

## Capabilities

### New Capabilities
- `event-dispatch`: dispatching outbox events, retries, terminal failure, idempotent consumption, inspection and manual retry.

### Modified Capabilities
- `transactional-outbox`: events gain a next-attempt time, and their status changes over time through dispatching.

## Non-goals

- A real message broker (SQS is the optional M7), real eSocial transmission, and dead-letter queues beyond the observable `FAILED` status.
- Exactly-once delivery: delivery is at-least-once, and consumers deduplicate by event id.

## Impact

- Backend:
  - application `OutboxDispatcher`, `RetryPolicy`, `OutboxService` and the ports `OutboxDispatchStore`, `IntegrationEventPublisher` and `TargetSimulation`;
  - the EJB timer `OutboxDispatchTimer`;
  - the JPA dispatch store (native `SKIP LOCKED` claim, conditional updates);
  - the simulated S-2220 receiver;
  - migration V6;
  - REST resources.
- Tests: Mockito (dispatch outcomes, retry policy), MySQL ITs (claim, concurrent claim with `SKIP LOCKED`, lease reclaim, fencing, idempotent receiver), API script and smoke steps.
- Frontend: Integração page, ASO page live status, navigation entry.
- Docs: ADR-009 and CLAUDE.md.
