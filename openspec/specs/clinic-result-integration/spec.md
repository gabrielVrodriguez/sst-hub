# clinic-result-integration Specification

## Purpose

Obtains occupational exam results from the external clinic over SOAP, records valid results to complete exams, and keeps every clinic request traceable, without letting integration failures change exams.

## Requirements

### Requirement: Request a result from the clinic
For an exam in status `RESULT_PENDING` with a clinic reference, a user SHALL be able to request the result from the clinic, sending the exam version they loaded. Exams in any other status, or without a clinic reference, SHALL be rejected without contacting the clinic.

#### Scenario: Exam not awaiting a result
- **WHEN** a user requests the result of a `SCHEDULED` exam
- **THEN** the request is rejected as an invalid state transition and the clinic is not contacted

#### Scenario: Exam without clinic reference
- **WHEN** a user requests the result of a `RESULT_PENDING` exam that has no clinic reference
- **THEN** the request is rejected with a validation error for `clinicReference`

### Requirement: Record a completed result
When the clinic returns a completed result for the exam's reference, the system SHALL validate it (matching reference, conclusion `FIT` or `UNFIT`, result time and professional identifier present), store it with the exam and change the exam to `COMPLETED` with a history entry naming the conclusion. The result SHALL be stored as received; the system SHALL NOT infer or change the professional conclusion.

#### Scenario: Fit result
- **WHEN** the clinic returns a completed `FIT` result for a `RESULT_PENDING` exam
- **THEN** the exam becomes `COMPLETED`, its result shows conclusion `FIT` with the result time and professional identifier, and the history records the completion

#### Scenario: Unfit result
- **WHEN** the clinic returns a completed `UNFIT` result
- **THEN** the exam becomes `COMPLETED` with conclusion `UNFIT`

### Requirement: Pending result
When the clinic reports the result as still pending, the exam SHALL remain `RESULT_PENDING` and the response SHALL tell the user the result is not available yet.

#### Scenario: Result not released yet
- **WHEN** the clinic answers that the result is pending
- **THEN** the exam status does not change and the response outcome is `PENDING`

### Requirement: Integration failures never change the exam
If the clinic does not know the reference, cannot be reached, does not answer within the time limit or returns an answer that fails validation, the exam SHALL remain unchanged and the request SHALL be rejected with a dedicated error: unknown reference (HTTP 422), unavailable or slow clinic (HTTP 503) and invalid answer (HTTP 502).

#### Scenario: Unknown reference
- **WHEN** the clinic answers that the reference does not exist
- **THEN** the response is HTTP 422 with `code` `CLINIC_REFERENCE_NOT_FOUND` and the exam remains `RESULT_PENDING`

#### Scenario: Clinic unavailable
- **WHEN** the clinic service is not reachable
- **THEN** the response is HTTP 503 with `code` `CLINIC_UNAVAILABLE` and the exam remains `RESULT_PENDING`

#### Scenario: Slow clinic
- **WHEN** the clinic does not answer within the time limit
- **THEN** the response arrives within 10 seconds as HTTP 503 with `code` `CLINIC_UNAVAILABLE` and the exam remains `RESULT_PENDING`

#### Scenario: Invalid answer
- **WHEN** the clinic answers `COMPLETED` without a professional conclusion
- **THEN** the response is HTTP 502 with `code` `CLINIC_INVALID_RESPONSE` and the exam remains `RESULT_PENDING`

### Requirement: Clinic request log
Every request to the clinic SHALL be logged for the exam with its time, outcome (`COMPLETED`, `PENDING`, `NOT_FOUND`, `UNAVAILABLE`, `INVALID_RESPONSE`), duration and a short summary without personal data. The log entry SHALL be kept even when the request fails. The exam detail SHALL return the most recent log entries.

#### Scenario: Failed request is logged
- **WHEN** a request to the clinic fails because the clinic is unavailable
- **THEN** the exam detail lists a log entry with outcome `UNAVAILABLE`, even though the exam did not change

#### Scenario: Successful request is logged
- **WHEN** a request completes the exam
- **THEN** the exam detail lists a log entry with outcome `COMPLETED` and its duration

### Requirement: Changes during the clinic request
If the exam changes between the moment the user loaded it and the recording of the result (for example, it was cancelled meanwhile), the result SHALL NOT be recorded and the request SHALL be rejected as a concurrent modification.

#### Scenario: Exam cancelled meanwhile
- **WHEN** a user requests a result with a version that is no longer current
- **THEN** the response is HTTP 409 with `code` `CONCURRENT_MODIFICATION` and no result is recorded

### Requirement: Result on the exam screen
The exam detail page SHALL offer "Buscar resultado na clínica" for exams awaiting a result, show the outcome to the user, display the recorded result (conclusion with text and icon, result time, professional identifier, external reference) for completed exams, and list the recent clinic requests.

#### Scenario: Completing from the console
- **WHEN** a user requests the result of an exam whose clinic answer is `FIT`
- **THEN** the page shows the exam as completed with conclusion "Apto" and the request appears in the log

#### Scenario: Clinic unavailable in the console
- **WHEN** the clinic is unavailable
- **THEN** the page shows a clear message, the exam stays awaiting its result and the failed request appears in the log
