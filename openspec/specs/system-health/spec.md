# system-health Specification

## Purpose

Lets operators and the web console verify that the backend is running and that its external dependencies (database and mock clinic SOAP provider) are reachable.

## Requirements

### Requirement: Health endpoint
The backend SHALL expose `GET /api/health`, returning JSON with the overall status (`UP` or `DOWN`) and the individual status of each checked dependency: `database` and `clinicProvider`.

#### Scenario: All dependencies available
- **WHEN** the database and the SOAP provider are reachable and `GET /api/health` is called
- **THEN** the response is HTTP 200 with overall status `UP` and every dependency `UP`

### Requirement: Unavailable dependency
If any checked dependency is unavailable, the overall status SHALL be `DOWN`, the response SHALL be HTTP 503 and the affected dependency SHALL report `DOWN` with a short error summary, without stack traces, credentials or personal data.

#### Scenario: SOAP provider down
- **WHEN** the SOAP provider is not deployed and `GET /api/health` is called
- **THEN** the response is HTTP 503 with overall status `DOWN`, `clinicProvider` `DOWN` with an error summary, and `database` `UP`

#### Scenario: Database down
- **WHEN** the database is unreachable and `GET /api/health` is called
- **THEN** the response is HTTP 503 with overall status `DOWN` and `database` `DOWN` with an error summary

### Requirement: Time-bounded checks
Each dependency check SHALL be time-bounded so that a slow or hung dependency cannot block the health response indefinitely.

#### Scenario: Unresponsive provider
- **WHEN** the SOAP provider accepts the connection but does not respond within the time limit
- **THEN** the health endpoint responds within 10 seconds with `clinicProvider` `DOWN`
