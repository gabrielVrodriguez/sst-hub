# employee-registry Specification

## Purpose

Maintains the employees whose occupational exams and ASOs are managed by SST Hub. Each employee belongs to one company, and their identifying data is personal data that must be validated and exposed minimally.

## Requirements

### Requirement: Register an employee
The system SHALL register an employee linked to an existing company with: full name (required, 3 to 150 characters), CPF (required), birth date (required), admission date (required), job title (required, up to 100 characters), department (required, up to 100 characters) and registration number (optional, up to 30 characters).

#### Scenario: Valid registration
- **WHEN** a user registers an employee with valid data for an existing company
- **THEN** the employee is stored, the response is HTTP 201 with its identifier, and it can be retrieved with its company reference

#### Scenario: Unknown company
- **WHEN** a user registers an employee referencing a company that does not exist
- **THEN** the registration is rejected with a validation error for `companyId`

#### Scenario: Missing company
- **WHEN** a user registers an employee without a company
- **THEN** the registration is rejected with a validation error for `companyId`

### Requirement: CPF validation
The CPF SHALL be accepted with or without punctuation, SHALL have 11 digits with valid check digits and SHALL NOT be a sequence of identical digits. It SHALL be stored as digits.

#### Scenario: Formatted input
- **WHEN** a user registers an employee with CPF `529.982.247-25`
- **THEN** the CPF is accepted and stored as `52998224725`

#### Scenario: Invalid check digits
- **WHEN** a user registers an employee with CPF `529.982.247-24`
- **THEN** the registration is rejected with a validation error for `cpf`

### Requirement: CPF unique per company
An employee's CPF SHALL be unique within their company. The same CPF MAY exist in different companies.

#### Scenario: Duplicate in the same company
- **WHEN** a user registers an employee whose CPF already exists in the same company
- **THEN** the registration is rejected with a conflict error for `cpf`

#### Scenario: Same person in another company
- **WHEN** a user registers an employee whose CPF exists only in a different company
- **THEN** the registration succeeds

### Requirement: Registration number unique per company
When present, the registration number SHALL be unique within the company.

#### Scenario: Duplicate registration number
- **WHEN** a user registers an employee with a registration number already used in the same company
- **THEN** the registration is rejected with a conflict error for `registrationNumber`

### Requirement: Date rules
The birth date SHALL be in the past, and the employee SHALL be at least 14 years old on the admission date. The admission date MAY be in the future.

#### Scenario: Underage on admission
- **WHEN** a user registers an employee who is 13 years old on the admission date
- **THEN** the registration is rejected with a validation error for `admissionDate`

#### Scenario: Future birth date
- **WHEN** a user registers an employee with a birth date after today
- **THEN** the registration is rejected with a validation error for `birthDate`

#### Scenario: Pre-admission registration
- **WHEN** a user registers an employee with an admission date next month
- **THEN** the registration succeeds

### Requirement: Update an employee
The system SHALL allow updating full name, birth date, admission date, job title, department and registration number with the same rules. The company and the CPF SHALL NOT change after registration.

#### Scenario: Change job title
- **WHEN** a user updates the job title of an existing employee
- **THEN** the new job title is stored and returned on retrieval

#### Scenario: Attempt to move to another company
- **WHEN** an update request carries a company different from the stored one
- **THEN** the update is rejected with a validation error for `companyId` and the employee is unchanged

### Requirement: Search employees
The system SHALL list employees ordered by full name, paginated, optionally filtered by company and by a search term that matches part of the full name (case-insensitive), the CPF digits or the registration number.

#### Scenario: Filter by company
- **WHEN** a user lists employees for one company
- **THEN** only that company's employees are returned

#### Scenario: Search by name fragment
- **WHEN** a user searches employees for "silva"
- **THEN** the list contains employees whose full name contains "silva", regardless of case

### Requirement: Minimal exposure of the CPF
Lists SHALL show the CPF masked (`***.982.247-**`). The full CPF SHALL only be returned for a single employee's detail. CPFs SHALL NOT be written to logs.

#### Scenario: Employee list
- **WHEN** a user lists employees
- **THEN** each item's CPF is masked

#### Scenario: Employee detail
- **WHEN** a user opens one employee
- **THEN** the full formatted CPF is shown

### Requirement: Employee screens
The web console SHALL provide an employees list (company filter, search, pagination, masked CPF), a registration form with company selection and a detail view with editing. Validation and conflict errors SHALL be shown next to the affected fields, and the company detail view SHALL link to that company's employees.

#### Scenario: Register from the console
- **WHEN** a user selects a company, fills the employee form with valid data and saves
- **THEN** a confirmation is shown and the user is taken to the employee's detail view

#### Scenario: From company to employees
- **WHEN** a user opens a company's detail view and follows its employees link
- **THEN** the employees list opens filtered by that company

### Requirement: Employee exams section
The employee detail page SHALL list the employee's exams (type, scheduled date, status) with links to their details and an action to schedule a new exam for that employee.

#### Scenario: Schedule from the employee page
- **WHEN** a user opens an employee and chooses to schedule an exam
- **THEN** the scheduling form opens with that employee preselected

#### Scenario: Employee without exams
- **WHEN** a user opens an employee without exams
- **THEN** the exams section states that there are no exams and offers the scheduling action
