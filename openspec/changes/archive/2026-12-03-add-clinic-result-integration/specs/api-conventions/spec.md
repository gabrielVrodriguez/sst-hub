# Spec Delta

## ADDED Requirements

### Requirement: Integration error codes
Failures of external integrations SHALL use dedicated codes in the shared error body, so clients can tell them apart from validation or state errors: `CLINIC_REFERENCE_NOT_FOUND` (HTTP 422), `CLINIC_UNAVAILABLE` (HTTP 503) and `CLINIC_INVALID_RESPONSE` (HTTP 502). Messages SHALL NOT expose hosts, stack traces or raw SOAP content.

#### Scenario: Clinic unavailable
- **WHEN** a request fails because the clinic cannot be reached
- **THEN** the response is HTTP 503 with `code` `CLINIC_UNAVAILABLE` and a message suggesting a later retry
