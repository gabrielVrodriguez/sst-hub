# company-registry Specification

## Purpose

Maintains the companies whose occupational health is managed by SST Hub. Every employee, exam and ASO ultimately belongs to a company, so company identity must be validated and unique.

## Requirements

### Requirement: Register a company
The system SHALL register a company with a required legal name (2 to 150 characters), an optional trade name (up to 150 characters) and a required CNPJ, and SHALL assign it a stable identifier.

#### Scenario: Valid registration
- **WHEN** a user registers a company with legal name "Metalúrgica Exemplo Ltda" and a valid CNPJ
- **THEN** the company is stored, the response is HTTP 201 with its identifier, and it can be retrieved by that identifier

#### Scenario: Missing legal name
- **WHEN** a user registers a company without a legal name
- **THEN** the registration is rejected with a validation error for `legalName`

### Requirement: CNPJ validation
The CNPJ SHALL support both the numeric and the alphanumeric format (Receita Federal, IN RFB 2.229/2024): 12 characters A–Z or 0–9 followed by 2 numeric check digits computed with modulo 11 over each character's value (ASCII code minus 48). It SHALL be accepted with or without punctuation and in any letter case, SHALL NOT be a sequence of identical characters, SHALL be stored as 14 uppercase characters and displayed as `XX.XXX.XXX/XXXX-00`.

#### Scenario: Formatted numeric input
- **WHEN** a user registers a company with CNPJ `11.222.333/0001-81`
- **THEN** the CNPJ is accepted and stored as `11222333000181`

#### Scenario: Alphanumeric CNPJ
- **WHEN** a user registers a company with CNPJ `12.abc.345/01de-35`
- **THEN** the CNPJ is accepted, stored as `12ABC34501DE35` and displayed as `12.ABC.345/01DE-35`

#### Scenario: Letters in the check digits
- **WHEN** a user registers a company with CNPJ `12.ABC.345/01DE-3A`
- **THEN** the registration is rejected with a validation error for `cnpj`

#### Scenario: Invalid check digits
- **WHEN** a user registers a company with CNPJ `11.222.333/0001-80`
- **THEN** the registration is rejected with a validation error for `cnpj`

#### Scenario: Repeated digits
- **WHEN** a user registers a company with CNPJ `11.111.111/1111-11`
- **THEN** the registration is rejected with a validation error for `cnpj`

### Requirement: Unique CNPJ
No two companies SHALL share a CNPJ, and the uniqueness SHALL hold under concurrent registrations.

#### Scenario: Duplicate CNPJ
- **WHEN** a user registers a company with a CNPJ that already belongs to another company
- **THEN** the registration is rejected with a conflict error for `cnpj` and the existing company is unchanged

### Requirement: Update a company
The system SHALL allow the legal name and trade name of an existing company to be updated with the same validation rules. The CNPJ SHALL NOT change after registration.

#### Scenario: Rename a company
- **WHEN** a user updates the trade name of an existing company
- **THEN** the new trade name is stored and returned on retrieval

#### Scenario: Attempt to change the CNPJ
- **WHEN** an update request carries a CNPJ different from the stored one
- **THEN** the update is rejected with a validation error for `cnpj` and the company is unchanged

### Requirement: Search companies
The system SHALL list companies ordered by legal name, paginated, optionally filtered by a search term that matches part of the legal or trade name (case-insensitive) or the beginning of the CNPJ (punctuation and letter case ignored).

#### Scenario: Search by name fragment
- **WHEN** a user searches for "metal"
- **THEN** the list contains the companies whose legal or trade name contains "metal", regardless of case

#### Scenario: Search by CNPJ
- **WHEN** a user searches for "11.222.333"
- **THEN** the list contains the company whose CNPJ starts with those characters

### Requirement: Company screens
The web console SHALL provide a companies list (search, pagination, formatted CNPJ, link to details), a registration form and a detail view with editing. Validation and conflict errors SHALL be shown next to the affected fields, and successful saves SHALL be confirmed.

#### Scenario: Register from the console
- **WHEN** a user fills the company form with valid data and saves
- **THEN** a confirmation is shown and the user is taken to the company's detail view

#### Scenario: Duplicate CNPJ in the form
- **WHEN** the API reports a CNPJ conflict
- **THEN** the form shows the conflict message under the CNPJ field and keeps the entered data
