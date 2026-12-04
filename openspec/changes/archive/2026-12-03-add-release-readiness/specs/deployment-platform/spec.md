# Spec Delta

## ADDED Requirements

### Requirement: Synthetic seed data
The project SHALL provide a seed command that populates a running stack with synthetic companies, employees, exams in every status, ASOs and delivered integration events, created through the public API so that every domain rule applies. Running the seed again SHALL NOT create duplicates and SHALL succeed.

#### Scenario: Seed a fresh stack
- **WHEN** the seed runs against a freshly started stack with an empty database
- **THEN** the console shows companies, employees, exams in each status, ASOs with conclusions `FIT` and `UNFIT`, and their integration events processed

#### Scenario: Seed again
- **WHEN** the seed runs a second time
- **THEN** it completes successfully and the number of records does not change

### Requirement: Continuous integration
Every push and pull request SHALL run, in a clean environment, the backend build with unit and MySQL integration tests on JDK 8, the frontend lint, tests and production build, and the strict specification validation, failing on any error.

#### Scenario: Pull request checks
- **WHEN** a pull request is opened against `develop`
- **THEN** the backend, frontend and specification checks run and report their result
