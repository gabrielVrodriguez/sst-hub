# aso-issuance Specification

## Purpose

Issues the ASO (Atestado de Saúde Ocupacional) for completed occupational exams, at most once per exam, and makes issued ASOs available for retrieval and listing.

## Requirements

### Requirement: Issue an ASO for a completed exam
A user SHALL be able to issue an ASO for an exam in status `COMPLETED` that has a recorded clinic result. The ASO SHALL record the issuance time and the conclusion exactly as recorded from the clinic. Issuing SHALL NOT change the exam.

#### Scenario: Completed exam
- **WHEN** a user issues an ASO for a `COMPLETED` exam with conclusion `FIT`
- **THEN** the response is HTTP 201 with the ASO, its conclusion is `FIT` and the exam detail links to it

#### Scenario: Exam not completed
- **WHEN** a user issues an ASO for an exam in status `SCHEDULED`, `RESULT_PENDING` or `CANCELLED`
- **THEN** the request is rejected with HTTP 409 and `code` `INVALID_STATE_TRANSITION`, and no ASO is created

#### Scenario: Unknown exam
- **WHEN** a user issues an ASO for an exam that does not exist
- **THEN** the response is HTTP 404

### Requirement: One ASO per exam
An exam SHALL have at most one ASO, also under concurrent requests.

#### Scenario: Second issuance
- **WHEN** a user issues an ASO for an exam that already has one
- **THEN** the response is HTTP 409 with `code` `CONFLICT` on field `examId` and no second ASO or integration event is created

### Requirement: ASO content is a snapshot
An ASO SHALL contain the data it attests as of its issuance: employee name, job title and department, company legal name and CNPJ, exam type and date, professional conclusion, result time, professional identifier and clinic reference. Later changes to the employee or company SHALL NOT change an issued ASO.

#### Scenario: Retrieve an ASO
- **WHEN** a user retrieves an issued ASO
- **THEN** the response contains the attested data, the exam and employee references and the issuance time

### Requirement: List ASOs
Users SHALL be able to list ASOs, newest first, filtered by company, employee and conclusion, with pagination.

#### Scenario: Filter by conclusion
- **WHEN** a user lists ASOs with conclusion `UNFIT`
- **THEN** only ASOs with conclusion `UNFIT` are returned

### Requirement: ASO screens
The web console SHALL offer "Emitir ASO" on completed exams without an ASO (after confirmation), link completed exams to their ASO, show the ASO as a document with its integration event status (text and icon), and list ASOs with filters. The screens SHALL be usable at 375px wide.

#### Scenario: Issue from the exam detail
- **WHEN** a user confirms "Emitir ASO" on a completed exam
- **THEN** the console shows the issued ASO with conclusion and an integration event awaiting dispatch
