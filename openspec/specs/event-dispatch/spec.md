# event-dispatch Specification

## Purpose

Delivers outbox events to integrated systems at least once, with bounded retries, visible terminal failures, safe concurrent processing and idempotent consumption.

## Requirements

### Requirement: Dispatch pending events
The system SHALL periodically deliver due `PENDING` events to the integration target and mark each delivered event `PROCESSED` with its processing time and attempt count.

#### Scenario: Event delivered
- **WHEN** an ASO is issued and the target is available
- **THEN** within a few seconds its event becomes `PROCESSED` with one attempt and a processing time

### Requirement: Bounded retries
A failed delivery SHALL be retried with increasing delays, up to 5 attempts. After the 5th failed attempt the event SHALL become `FAILED` with a summary of the last error, and SHALL remain listed. Error summaries SHALL NOT contain the payload.

#### Scenario: Target temporarily unavailable
- **WHEN** a delivery fails and fewer than 5 attempts were made
- **THEN** the event returns to `PENDING` with a later next-attempt time and the last error

#### Scenario: Retries exhausted
- **WHEN** the 5th attempt fails
- **THEN** the event is `FAILED` with 5 attempts and the last error, and it is no longer retried automatically

### Requirement: Manual retry
A user SHALL be able to retry a `FAILED` event, which makes it due immediately with a new attempt budget. Retrying an event in any other status SHALL be rejected as an invalid state transition.

#### Scenario: Retry a failed event
- **WHEN** a user retries a `FAILED` event and the target is available
- **THEN** the event becomes `PENDING` and is then delivered and marked `PROCESSED`

#### Scenario: Retry a processed event
- **WHEN** a user retries a `PROCESSED` event
- **THEN** the response is HTTP 409 with `code` `INVALID_STATE_TRANSITION`

### Requirement: Safe concurrent dispatching
Concurrent dispatcher executions (threads or nodes) SHALL NOT deliver the same event at the same time. Events claimed by an execution that stopped before finishing SHALL become claimable again after a lease expires. A stale execution SHALL NOT overwrite the state recorded by a newer attempt.

#### Scenario: Two executions claim at the same time
- **WHEN** two executions claim due events concurrently
- **THEN** each event is claimed by at most one of them

#### Scenario: Execution stopped mid-delivery
- **WHEN** an event stays `PROCESSING` beyond its lease
- **THEN** a later execution claims it again with the next attempt number

### Requirement: Idempotent consumption
The integration target SHALL apply each event at most once, identified by its event id, and SHALL count duplicate deliveries instead of repeating their effect.

#### Scenario: Acknowledgement lost
- **WHEN** the target processes an event but the dispatcher sees the delivery as failed and delivers it again
- **THEN** the target keeps a single receipt for the event, counts one duplicate, and the event ends `PROCESSED` with 2 attempts

### Requirement: Inspect integration events
Users SHALL be able to list events newest first, filtered by status, with type, aggregate, status, attempts, next attempt time, last error, creation and processing times, and see counts per status.

#### Scenario: Filter failed events
- **WHEN** a user lists events with status `FAILED`
- **THEN** only failed events are returned with their last error

### Requirement: Simulated integration target
For demonstrations and tests, the simulated S-2220 target SHALL support the modes `NORMAL`, `UNAVAILABLE` and `ACK_LOST`, report its mode, the number of events received and duplicates ignored, and allow changing the mode.

#### Scenario: Target unavailable
- **WHEN** the mode is `UNAVAILABLE`
- **THEN** deliveries fail and events are retried as specified

### Requirement: Integration screen
The web console SHALL offer an "Integração" page with counts per status, the event list (status with text and icon, attempts, next attempt, last error), a confirmed "Reprocessar" action for failed events and the target mode with its counters, refreshing automatically. The ASO page SHALL refresh its event status until the event is processed or failed. The screens SHALL be usable at 375px wide.

#### Scenario: Watching an event being delivered
- **WHEN** a user issues an ASO and stays on its page
- **THEN** the event status changes from "Pendente" to "Processado" without reloading
