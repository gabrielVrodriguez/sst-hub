# api-conventions Specification

## Purpose

Defines the response conventions shared by every SST Hub REST endpoint, so that clients handle errors, validation feedback and paginated lists in one consistent way.

## Requirements

### Requirement: Error response body
Every error response from the REST API SHALL use one JSON body with a stable machine-readable `code`, a human-readable `message` and, for validation failures, a `fieldErrors` list. Error bodies SHALL NOT contain stack traces or internal class names.

#### Scenario: Resource not found
- **WHEN** a client requests a company or employee id that does not exist
- **THEN** the response is HTTP 404 with `code` `NOT_FOUND` and a message naming the resource type

#### Scenario: Unexpected failure
- **WHEN** an unexpected server error occurs while handling a request
- **THEN** the response is HTTP 500 with `code` `INTERNAL_ERROR` and a generic message, and the details are only written to the server log

### Requirement: Validation errors
Requests with invalid input SHALL be rejected with HTTP 400 and `code` `VALIDATION_ERROR`, listing every invalid field with its name and a message, so a form can show all problems at once.

#### Scenario: Several invalid fields
- **WHEN** a client submits a company with an empty legal name and an invalid CNPJ
- **THEN** the response is HTTP 400 with `fieldErrors` entries for both `legalName` and `cnpj`

#### Scenario: Malformed JSON
- **WHEN** a client sends a body that is not valid JSON
- **THEN** the response is HTTP 400 with `code` `MALFORMED_REQUEST`

### Requirement: Conflict errors
Requests that would violate a uniqueness rule SHALL be rejected with HTTP 409 and `code` `CONFLICT`, naming the conflicting field.

#### Scenario: Duplicate identifier
- **WHEN** a client registers a company whose CNPJ already exists
- **THEN** the response is HTTP 409 with `code` `CONFLICT` and a `fieldErrors` entry for `cnpj`

### Requirement: Pagination envelope
List endpoints SHALL return `items`, `page` (zero-based), `size`, `totalItems` and `totalPages`. They SHALL accept `page` and `size` parameters, with a default size of 20 and a maximum of 100.

#### Scenario: Default page
- **WHEN** a client lists companies without pagination parameters
- **THEN** the response contains at most 20 items, `page` 0 and the total counts

#### Scenario: Size above the limit
- **WHEN** a client requests `size=500`
- **THEN** the response is HTTP 400 with `code` `VALIDATION_ERROR` for `size`

### Requirement: State conflict errors
Requests that are valid in shape but not allowed in the resource's current state SHALL be rejected with HTTP 409: `code` `INVALID_STATE_TRANSITION` when the action is not allowed from the current status, and `code` `CONCURRENT_MODIFICATION` when the resource was changed by another request in the meantime. The message SHALL tell the user what happened.

#### Scenario: Invalid transition
- **WHEN** a client reschedules an exam that was cancelled
- **THEN** the response is HTTP 409 with `code` `INVALID_STATE_TRANSITION`

#### Scenario: Concurrent modification
- **WHEN** a client's change loses a race with another change to the same exam
- **THEN** the response is HTTP 409 with `code` `CONCURRENT_MODIFICATION`

### Requirement: Integration error codes
Failures of external integrations SHALL use dedicated codes in the shared error body, so clients can tell them apart from validation or state errors: `CLINIC_REFERENCE_NOT_FOUND` (HTTP 422), `CLINIC_UNAVAILABLE` (HTTP 503) and `CLINIC_INVALID_RESPONSE` (HTTP 502). Messages SHALL NOT expose hosts, stack traces or raw SOAP content.

#### Scenario: Clinic unavailable
- **WHEN** a request fails because the clinic cannot be reached
- **THEN** the response is HTTP 503 with `code` `CLINIC_UNAVAILABLE` and a message suggesting a later retry
