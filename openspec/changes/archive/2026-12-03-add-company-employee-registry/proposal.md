# Proposal

## Why

Every occupational-health workflow starts from two records: the company and its employees. Exams (M2), clinic results (M3) and ASO issuance (M4) all reference them, so they must exist with trustworthy identifiers and validation before any of those flows can be built (Blueprint §6, UC-01 and UC-02; roadmap milestone M1). This is also the first milestone that persists business data, so it establishes the database schema lifecycle, the persistence adapters and the API conventions that the following milestones will reuse.

## What Changes

- Company registry: register, view, edit and search companies. Each company has a legal name, an optional trade name and a CNPJ that is check-digit validated and unique, in both the numeric and the alphanumeric format (IN RFB 2.229/2024, issued since July 2026).
- Employee registry: register, view, edit and search employees linked to an existing company. Each employee has a full name, a check-digit-validated CPF that is unique within the company, a birth date, an admission date, a job title, a department and an optional registration number. The CPF is masked in lists.
- REST API under `/api/companies` and `/api/employees` with pagination and filtering.
- Shared API conventions: a single error body with field-level validation errors, and a single pagination envelope.
- Versioned database schema migrations, applied automatically before the backend starts. The backend refuses to start if the schema does not match its persistence mapping.
- Web console screens for both registries (list with search and pagination, create, view and edit forms), usable on mobile (≥375px) and desktop.
- Synthetic data only. Identifiers are fictitious but structurally valid.

### Assumptions to confirm in review

- CNPJ and CPF are stored normalized (no punctuation; the CNPJ in uppercase, since it may contain letters), accepted with or without punctuation, and displayed formatted.
- A company's CNPJ, and an employee's company and CPF, cannot be changed after creation. Correcting them means registering a new record.
- The CPF is unique per company, not globally, because the same person may work for two client companies.
- An employee must be at least 14 years old on the admission date (the minimum legal working age for apprentices in Brazil). An admission date in the future is allowed, because admission exams happen before admission.
- There is no deletion or deactivation in this milestone. Records are only created and updated.

## Capabilities

### New Capabilities
- `company-registry`: company records, CNPJ validation and uniqueness, search and maintenance through the API and the web console.
- `employee-registry`: employee records linked to companies, CPF validation and per-company uniqueness, age and date rules, CPF masking, search and maintenance through the API and the web console.
- `api-conventions`: error response format, validation error details, HTTP status usage and the pagination envelope shared by every REST endpoint.

### Modified Capabilities
- `deployment-platform`: adds versioned schema migrations applied before the backend starts, and schema validation at startup.
- `web-console`: adds mobile usability from 375px and the registry entries in the navigation.

## Non-goals

- Exams, ASO, Outbox, authentication and audit trail.
- Deactivation or deletion of records, and company or employee history.
- Bulk import, seed data (M6) and real CNPJ/CPF lookup against government services.

## Impact

- Backend: domain model (`Company`, `Employee`, `Cnpj`, `Cpf`), application services and ports, JPA persistence adapter, REST resources, exception mappers and `persistence.xml`.
- Database: first schema migrations (`company`, `employee`), applied by a Flyway container in the compose stack.
- Tests: domain and application unit tests, persistence integration tests against MySQL (Testcontainers), REST mapping tests and extended smoke tests.
- Frontend: registry screens, data table, form components, and the dependencies TanStack Table, react-hook-form, zod and sonner (toasts).
- Runtime: a new one-shot `db-migrate` service in `docker-compose.yml`.
