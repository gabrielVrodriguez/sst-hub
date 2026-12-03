# ADR-009 — Outbox dispatcher: EJB timer with SKIP LOCKED claiming

- **Status:** Accepted
- **Date:** 2026-12-03

## Context

ADR-003 accepted the Transactional Outbox and left the dispatcher mechanism to be validated. The dispatcher must:
- claim work safely when several executions run at the same time (threads or nodes);
- survive an execution that stops mid-delivery;
- keep retries bounded and failures observable;
- avoid holding database transactions or connections while delivering to a remote system.

## Decision

- **Scheduling:** a `@Singleton` EJB with a non-persistent `@Schedule` (every 2 seconds) calls the application's `OutboxDispatcher`. The timer method runs without a transaction (`NOT_SUPPORTED`). WildFly skips a fire while the previous execution on that node is still running.
- **Claiming:** a short `REQUIRES_NEW` transaction selects due events with `SELECT … FOR UPDATE SKIP LOCKED` (MySQL 8), marks them `PROCESSING`, increments `attempts` and sets `claimed_until = now + 60 s`, then commits. Concurrent claimers skip locked rows instead of waiting. An event still `PROCESSING` after its lease is claimable again.
- **Delivery:** happens outside any transaction, through the `IntegrationEventPublisher` port.
- **Recording the outcome:** each outcome is recorded in its own transaction with a conditional update fenced by the attempt number (`WHERE event_id = ? AND status = 'PROCESSING' AND attempts = ?`), so a stale execution cannot overwrite a newer attempt.
- **Retries:** at most 5 attempts with exponential backoff (2 s doubling, capped at 5 minutes). Then the event becomes `FAILED`, stays visible and can be retried manually.
- **Delivery semantics:** at-least-once. Consumers deduplicate by event id.

## Consequences

- No extra dependency and no timer tables; the container manages the timer lifecycle.
- Running the backend on several nodes is safe: every node dispatches, and the claim partitions the work.
- An event can be delivered more than once (lost acknowledgement, expired lease), so idempotent consumers are mandatory. The simulated receiver demonstrates this.
- Dispatch latency is bounded by the timer interval plus the backoff schedule.
- The 60-second lease must exceed the publisher's own timeouts; fencing protects state if it does not.

## Alternatives considered

- Polling with `SELECT … FOR UPDATE` without `SKIP LOCKED`: concurrent dispatchers would queue behind each other's locks.
- Claiming with an optimistic `UPDATE … WHERE status = 'PENDING'` per row: correct, but more round trips and contention; `SKIP LOCKED` claims a batch in one statement.
- Persistent EJB timers or Quartz: they add timer tables and cluster configuration without benefit, because the outbox table already holds the state.
- `ManagedScheduledExecutorService` (Concurrency Utilities): viable, but needs manual lifecycle handling that the EJB timer provides declaratively.
- Change data capture (Debezium) reading the binlog: powerful, but heavy infrastructure for a prototype.
