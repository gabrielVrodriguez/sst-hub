# Design

## Context

- M4 writes `outbox_event` rows (`PENDING`, zero attempts) atomically with each ASO.
- ADR-003 requires:
  - safe claiming, so concurrent executions do not process the same event;
  - bounded retries, explicit status, attempts and last error;
  - idempotent processing and at-least-once delivery.
- ADR-003 named a container-managed EJB timer as the leading candidate, pending validation.

## Goals / Non-Goals

**Goals:**
- No event is lost and none stays stuck forever: a crashed execution's events become claimable again.
- No event is processed by two executions at the same time.
- Bounded, observable retries; terminal failures are visible and can be retried by a user.
- Duplicate deliveries have no duplicate effect.

**Non-Goals:**
- Exactly-once delivery, ordering guarantees across aggregates, and a real broker (M7).

## Decisions

### D1 — Scheduling: EJB timer (ADR-009)
- `OutboxDispatchTimer` is a `@Singleton` EJB with `@Schedule(second = "*/2", minute = "*", hour = "*", persistent = false)` and `@TransactionAttribute(NOT_SUPPORTED)`. It calls the CDI `OutboxDispatcher`.
- Overlapping executions on one node are skipped by the container: WildFly skips a fire while the previous one is still running. Across nodes, safety comes from the claim (D2), not from the timer.
- Non-persistent timers are recreated on deployment, with no timer table and no state to migrate. A missed fire is harmless because the next one picks up all due events.
- **Why not a CDI `ManagedScheduledExecutorService` or an external scheduler:** the EJB timer is the standard Java EE 8 mechanism, managed by the container (lifecycle, undeploy) and needs no extra dependency. Quartz would add a library and tables for no benefit here.

### D2 — Claiming with `SKIP LOCKED` and a lease
- `claim(limit, now, lease)` runs in its own short transaction (`REQUIRES_NEW`):
  1. `SELECT id … WHERE (status = 'PENDING' AND next_attempt_at <= now) OR (status = 'PROCESSING' AND claimed_until < now) ORDER BY id LIMIT n FOR UPDATE SKIP LOCKED`;
  2. `UPDATE … SET status = 'PROCESSING', attempts = attempts + 1, claimed_until = now + lease` for those ids;
  3. commit, which releases the row locks.
- A concurrent execution skips the locked rows instead of waiting. After the commit the rows are `PROCESSING` and no longer match, until their lease (60 s) expires, which is how events of a crashed execution are recovered.
- Delivery happens **outside** any transaction (no lock or connection held during I/O, as in M3).

### D3 — Fencing with the attempt number
- `markProcessed(eventId, attempt, now)` and `markFailed/scheduleRetry(eventId, attempt, …)` are conditional updates: `… WHERE event_id = ? AND status = 'PROCESSING' AND attempts = ?`.
- If the lease expired and another execution reclaimed the event (attempts incremented), the stale execution's update matches 0 rows and is ignored (logged).

### D4 — Retry policy
- At most 5 attempts. After a failed attempt *n* < 5, the event returns to `PENDING` with `next_attempt_at = now + 2 s × 2^(n−1)`, capped at 5 minutes; with `n` = 1–4 the delays are 2, 4, 8 and 16 s.
- After the 5th failure the event becomes `FAILED` (terminal) with the last error (≤ 255 characters, no payload).
- `POST /api/outbox/{eventId}/retry` sets a `FAILED` event back to `PENDING`, due now, with attempts reset to 0; the last error is kept until the next attempt. Other statuses are rejected with 409 `INVALID_STATE_TRANSITION`.

### D5 — Publishing port and simulated S-2220 receiver
- Port `IntegrationEventPublisher.publish(OutboxMessage)`, where the message carries `eventId`, type, aggregate, the JSON payload and the attempt. It throws `EventDeliveryException` (or any runtime exception) on failure. The future SQS adapter implements the same port (M7).
- `SimulatedS2220Receiver` represents another system that shares the database for simplicity. In its own transaction it runs `INSERT INTO s2220_receipt (event_id, …) … ON DUPLICATE KEY UPDATE duplicate_deliveries = duplicate_deliveries + 1`. This makes it an idempotent consumer: the receipt (the "business effect") exists once per event id.
- Simulation modes (in memory, port `TargetSimulation`):
  - `NORMAL`;
  - `UNAVAILABLE`: throws before receiving;
  - `ACK_LOST`: on attempt 1, receives the event and then throws, as if the acknowledgement was lost; the retry is then a duplicate.
- `GET /api/outbox/target` returns the mode, events received and duplicates ignored. `PUT` changes the mode; this is a demo control.

### D6 — Schema (V6)
- `outbox_event`:
  - `next_attempt_at TIMESTAMP(3) NOT NULL`, backfilled from `created_at`;
  - `claimed_until TIMESTAMP(3) NULL`;
  - index `(status, next_attempt_at, id)`.
- `s2220_receipt`: `event_id` as the PK, `event_type`, `aggregate_id`, `received_at`, `duplicate_deliveries`.

### D7 — Read side and REST
- `GET /api/outbox?status&page&size` lists events newest first.
- `GET /api/outbox/summary` returns counts per status.
- The ASO event view gains `nextAttemptAt`.

### D8 — Frontend
- "Integração" page (`/integracao`), refreshing every 3 s:
  - status counters (badges with text and icon);
  - the receiver panel (mode `NativeSelect`, received and duplicates counters);
  - the event table, with cards on mobile: type, aggregate link, status, attempts, next attempt, last error and "Reprocessar" for `FAILED`, behind a confirmation.
- The ASO page refreshes while its event is `PENDING` or `PROCESSING`.

### D9 — Tests
- **Unit:** retry policy schedule; dispatcher outcomes (success, failure with retry, final failure, runtime exception, a fenced update ignored, empty batch).
- **ITs on MySQL:**
  - the claim marks and increments, and skips events that are not yet due;
  - two concurrent claim transactions get disjoint sets (`SKIP LOCKED`);
  - an expired lease is reclaimed;
  - fencing rejects a stale update;
  - the receiver deduplicates and counts the duplicate;
  - manual retry only applies to `FAILED`.
- **API script on the stack:** `UNAVAILABLE` leads to retries and then `FAILED`, and a manual retry plus `NORMAL` leads to `PROCESSED`; `ACK_LOST` leads to `PROCESSED` with 2 attempts and one ignored duplicate.
- **Smoke:** the issued ASO's event reaches `PROCESSED`.

## Risks / Trade-offs

- [At-least-once] → Consumers must deduplicate by event id; the receiver demonstrates it.
- [Lease too short for a slow delivery] → Delivery is bounded by the publisher's own timeouts (a remote publisher would use timeouts well below 60 s); fencing prevents corruption if it happens anyway.
- [The receiver shares the database] → A simplification for the prototype; the port keeps it replaceable.
- [The timer runs in every node] → Correct by design (D2), and it scales out.

## Migration Plan

V6 adds columns (with a backfill) and a table. Rollback in development is `docker compose down -v`.
