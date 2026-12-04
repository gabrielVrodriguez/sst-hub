# exam-lifecycle Specification

## Purpose

Schedules occupational exams for employees and enforces their lifecycle, so that results and ASOs are only ever attached to exams in a valid state and every status change is traceable.

## Requirements

### Requirement: Schedule an exam
The system SHALL schedule an exam for an existing employee with a required exam type (admission, periodic, return to work, risk change or dismissal), a required scheduled date that is not in the past and an optional clinic reference (up to 30 characters). A new exam SHALL start in status `SCHEDULED` and receive a stable identifier.

#### Scenario: Valid scheduling
- **WHEN** a user schedules a periodic exam for an existing employee for next week
- **THEN** the exam is stored with status `SCHEDULED`, the response is HTTP 201 with its identifier, and it can be retrieved with the employee and company names

#### Scenario: Unknown employee
- **WHEN** a user schedules an exam for an employee that does not exist
- **THEN** the request is rejected with a validation error for `employeeId`

#### Scenario: Date in the past
- **WHEN** a user schedules an exam for yesterday
- **THEN** the request is rejected with a validation error for `scheduledDate`

#### Scenario: Missing type
- **WHEN** a user schedules an exam without an exam type
- **THEN** the request is rejected with a validation error for `examType`

### Requirement: One open exam per type and employee
An employee SHALL NOT have two open exams (`SCHEDULED` or `RESULT_PENDING`) of the same type at the same time, and this SHALL hold under concurrent requests. Completed or cancelled exams do not count.

#### Scenario: Duplicate open exam
- **WHEN** a user schedules a periodic exam for an employee who already has a scheduled periodic exam
- **THEN** the request is rejected with a conflict error for `examType`

#### Scenario: After cancellation
- **WHEN** the employee's open periodic exam was cancelled and a user schedules a new periodic exam
- **THEN** the scheduling succeeds

#### Scenario: Different type
- **WHEN** an employee has a scheduled periodic exam and a user schedules a return-to-work exam
- **THEN** the scheduling succeeds

### Requirement: Unique clinic reference
When present, the clinic reference SHALL be unique across all exams.

#### Scenario: Reference already used
- **WHEN** a user schedules an exam with a clinic reference already assigned to another exam
- **THEN** the request is rejected with a conflict error for `clinicReference`

### Requirement: Status transitions
The system SHALL allow only these transitions: `SCHEDULED` → `RESULT_PENDING` (exam performed), `SCHEDULED` → `SCHEDULED` (reschedule to a date not in the past), and `SCHEDULED` or `RESULT_PENDING` → `CANCELLED` (with a reason of 3 to 500 characters). `COMPLETED` and `CANCELLED` SHALL be terminal. Any other transition SHALL be rejected without changing the exam.

#### Scenario: Exam performed
- **WHEN** a user registers that a scheduled exam was performed
- **THEN** the exam status becomes `RESULT_PENDING`

#### Scenario: Reschedule
- **WHEN** a user reschedules a scheduled exam to a future date
- **THEN** the scheduled date changes and the status remains `SCHEDULED`

#### Scenario: Reschedule after performed
- **WHEN** a user tries to reschedule an exam that is `RESULT_PENDING`
- **THEN** the request is rejected as an invalid state transition and the exam is unchanged

#### Scenario: Cancel with reason
- **WHEN** a user cancels a scheduled exam with the reason "Funcionário desligado antes do exame"
- **THEN** the status becomes `CANCELLED` and the reason is recorded

#### Scenario: Cancel without reason
- **WHEN** a user cancels an exam without a reason
- **THEN** the request is rejected with a validation error for `reason`

#### Scenario: Change a cancelled exam
- **WHEN** a user tries to register as performed, reschedule or cancel a `CANCELLED` exam
- **THEN** the request is rejected as an invalid state transition

### Requirement: Clinic reference while scheduled
The clinic reference SHALL be editable while the exam is open (`SCHEDULED` or `RESULT_PENDING`), because clinics usually issue the protocol at the visit, and SHALL NOT change once the exam is `COMPLETED` or `CANCELLED`.

#### Scenario: Set reference on a scheduled exam
- **WHEN** a user sets the clinic reference of a scheduled exam
- **THEN** the reference is stored

#### Scenario: Set reference while awaiting the result
- **WHEN** a user sets the clinic reference of an exam that is `RESULT_PENDING`
- **THEN** the reference is stored

#### Scenario: Change reference after completion
- **WHEN** a user tries to change the clinic reference of a `COMPLETED` exam
- **THEN** the request is rejected as an invalid state transition

### Requirement: Status history
Every status change, including the initial scheduling and each reschedule, SHALL be recorded with the previous status, the new status, the time of the change and a note (the cancellation reason, or the old and new dates for a reschedule). The exam detail SHALL return the history in chronological order.

#### Scenario: History of a cancelled exam
- **WHEN** a user schedules an exam, registers it as performed and then cancels it with a reason
- **THEN** the exam detail lists three history entries in order: scheduled, result pending, cancelled with the reason

### Requirement: Concurrent changes
When two requests change the same exam concurrently, only the first SHALL succeed; the second SHALL be rejected as a concurrent modification instead of overwriting the first.

#### Scenario: Stale update
- **WHEN** two users load the same scheduled exam and both submit a transition
- **THEN** one transition is applied and the other request is rejected as a concurrent modification

### Requirement: Search exams
The system SHALL list exams ordered by scheduled date (most recent first), paginated, optionally filtered by employee, company, status and type, each item carrying the employee and company names.

#### Scenario: Filter by status
- **WHEN** a user lists exams with status `RESULT_PENDING`
- **THEN** only exams awaiting results are returned

#### Scenario: Exams of an employee
- **WHEN** a user lists exams for one employee
- **THEN** only that employee's exams are returned

### Requirement: Exam screens
The web console SHALL provide an exams list (status and type filters, pagination, status shown with text and icon), a scheduling form with employee search, and an exam detail page that shows the data, the history timeline and only the actions valid for the current status. Cancellation SHALL ask for confirmation and a reason.

#### Scenario: Actions follow the status
- **WHEN** a user opens a `RESULT_PENDING` exam
- **THEN** the cancel action is available and the reschedule and register-performed actions are not

#### Scenario: Cancel from the console
- **WHEN** a user chooses to cancel an exam, enters a reason and confirms
- **THEN** the exam is shown as cancelled and the reason appears in the history

### Requirement: Completion through a recorded result
An exam SHALL become `COMPLETED` only by recording a validated clinic result while it is `RESULT_PENDING`. A `COMPLETED` exam SHALL NOT receive another result, so a conflicting result can never replace the recorded one.

#### Scenario: Second result for a completed exam
- **WHEN** a result is recorded for an exam that is already `COMPLETED`
- **THEN** it is rejected as an invalid state transition and the original result is kept
