# Tasks

Branch: `feature/company-employee-registry` (from `develop`). Commit at least once per task group, following Conventional Commits.

## 1. Schema migrations

- [x] 1.1 Write `V1__create_company.sql` and `V2__create_employee.sql` in `backend/src/main/resources/db/migration` (named unique constraints, foreign key, search indexes, InnoDB/utf8mb4); verify the SQL applies cleanly to an empty MySQL 8.4
- [x] 1.2 Add the `db-migrate` service (Flyway CLI image pinned to an exact version, migrations mounted read-only, credentials from the existing variables) and make `wildfly` depend on its successful completion; verify `docker compose up --build` applies V1–V2 on an empty volume, that a restart re-applies nothing (`flyway info` shows both as Success), and that a deliberately broken migration keeps `wildfly` from starting (then revert it)

## 2. Domain model

- [ ] 2.1 Implement `DomainValidationException` (field errors) and the `Cnpj` (numeric and alphanumeric, ASCII−48 modulo 11) and `Cpf` value objects (parse with normalization and uppercasing, check digits, repeated-character rejection, `format`, `masked`); verify with unit tests covering every CNPJ/CPF scenario in the specs, the official alphanumeric example `12.ABC.345/01DE-35` and boundary cases
- [ ] 2.2 Implement `Company` (required/length rules, immutable CNPJ, updates) and `Employee` (required/length rules, immutable company and CPF, birth date in the past, minimum age 14 on admission with a supplied reference date); verify with unit tests, including the 14th-birthday boundary and future admission dates

## 3. Application layer

- [ ] 3.1 Define the ports `CompanyRepository` and `EmployeeRepository`, the `PageRequest`/`PageResult` types, the search criteria, the commands and views, and the application exceptions `NotFoundException` and `ConflictException`; verify the module compiles with no JPA, JAX-RS or WildFly imports under `application` or `domain` (grep check)
- [ ] 3.2 Implement `CompanyService` and `EmployeeService` (`@ApplicationScoped` and `@Transactional`; register, update, get, search; uniqueness pre-checks; injected `Clock`) and a `Clock` producer in `infrastructure.config`; verify with Mockito unit tests for success, conflict, not-found, unknown company, immutable-field and pagination cases

## 4. Persistence adapter

- [ ] 4.1 Add `persistence.xml` (JTA PU `sst-hub`, `SstHubDS`, `hbm2ddl.auto=validate`), the JPA entities, mappers and repository adapters (search with JOIN projection, count queries, stable ordering, flush and constraint-name translation to `ConflictException`); verify the WAR deploys and that a missing table makes the deployment fail with the table named
- [ ] 4.2 Add the integration test setup (Failsafe, Testcontainers MySQL 8.4, Flyway Java API applying the same migrations, `RESOURCE_LOCAL` test PU with Hibernate 5.3, all test-scoped and Java 8 compatible) and `*IT` tests for both repositories (save and find, search filters and pagination, unique-constraint translation, CPF reused across companies); verify `./mvnw verify` runs them green and `-DskipITs` skips them

## 5. REST API

- [ ] 5.1 Implement the API conventions: `ErrorResponse`, `PageResponse`, `RequestValidationException`, explicit request validation with `Validator`, and exception mappers for validation, malformed JSON, not-found, conflict and unexpected errors (logged with a correlation id); verify with unit tests per mapper and status code
- [ ] 5.2 Implement `CompanyResource` (`POST`, `GET` list with `q`/`page`/`size`, `GET /{id}`, `PUT /{id}`) and `EmployeeResource` (the same, plus a `companyId` filter, a masked CPF in list items and the full CPF in detail) with request and response DTOs; verify with DTO mapping unit tests and, on the running stack, curl calls covering 201, 200, 400 (field errors, malformed JSON, size over 100), 404 and 409
- [ ] 5.3 Extend `scripts/smoke.sh` and `scripts/smoke.ps1` to register a company and an employee (accepting 201 or 409 so reruns pass) and find them through search; verify both scripts pass twice in a row

## 6. Web console

- [ ] 6.1 Add the frontend dependencies (TanStack Query and Table, react-hook-form, zod, @hookform/resolvers, sonner) and the shadcn components; implement `src/lib/documents.ts` (format, mask and validate CNPJ/CPF) and the `src/api/client.ts` error model (`ApiError` with field errors); verify with Vitest tests for documents and error parsing, and with `npm run build`
- [ ] 6.2 Add the navigation entries with section-aware active state, and the shared building blocks (responsive `DataTable` with mobile card rendering, form field components with error display, pagination control, empty and error states); verify with component tests and visually at 375px and 1366px
- [ ] 6.3 Implement the company screens (list with search and pagination, create form, detail with edit, link to its employees) with API field errors mapped onto inputs and toasts on save; verify with Vitest tests (list states, conflict shown under CNPJ) and manually against the running stack at 375px and 1366px
- [ ] 6.4 Implement the employee screens (list with company filter from the URL, search and pagination, masked CPF; create form with company combobox; detail with edit) with the same error handling; verify with Vitest tests (filter from URL, age rule error shown) and manually at 375px and 1366px

## 7. Integration and documentation

- [ ] 7.1 Update `CLAUDE.md` (migrations folder, `db-migrate` service, integration tests and `-DskipITs`, layering rules for transactions in application services) and record the migration approach as ADR-008; verify the documented commands run as written
- [ ] 7.2 End-to-end verification from a clean state (`docker compose down -v`, fresh clone, images rebuilt): the stack reaches healthy, a company and an employee are registered through the console on desktop and at 375px, both smoke scripts pass, and `./mvnw clean verify`, `npm test` and `openspec validate --strict` succeed

## Workflow follow-up

- Review the diff with the project owner, then merge `feature/company-employee-registry` into `develop` (`--no-ff`).
- Archive the change after acceptance.
- Cut `release/0.2.0`, merge into `main`, tag `v0.2.0` and merge back into `develop`.
