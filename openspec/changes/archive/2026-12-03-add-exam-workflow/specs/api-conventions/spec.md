# Spec Delta

## ADDED Requirements

### Requirement: State conflict errors
Requests that are valid in shape but not allowed in the resource's current state SHALL be rejected with HTTP 409: `code` `INVALID_STATE_TRANSITION` when the action is not allowed from the current status, and `code` `CONCURRENT_MODIFICATION` when the resource was changed by another request in the meantime. The message SHALL tell the user what happened.

#### Scenario: Invalid transition
- **WHEN** a client reschedules an exam that was cancelled
- **THEN** the response is HTTP 409 with `code` `INVALID_STATE_TRANSITION`

#### Scenario: Concurrent modification
- **WHEN** a client's change loses a race with another change to the same exam
- **THEN** the response is HTTP 409 with `code` `CONCURRENT_MODIFICATION`
