# Spec Delta

## MODIFIED Requirements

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

## ADDED Requirements

### Requirement: Completion through a recorded result
An exam SHALL become `COMPLETED` only by recording a validated clinic result while it is `RESULT_PENDING`. A `COMPLETED` exam SHALL NOT receive another result, so a conflicting result can never replace the recorded one.

#### Scenario: Second result for a completed exam
- **WHEN** a result is recorded for an exam that is already `COMPLETED`
- **THEN** it is rejected as an invalid state transition and the original result is kept
