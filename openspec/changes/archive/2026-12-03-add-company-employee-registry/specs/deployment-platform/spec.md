# Spec Delta

## ADDED Requirements

### Requirement: Versioned schema migrations
The database schema SHALL be defined by versioned, ordered migration scripts stored in the repository, applied automatically to the database before the backend starts, and applied at most once each.

#### Scenario: Empty database
- **WHEN** the stack starts against an empty database
- **THEN** every migration is applied in order before the backend is deployed

#### Scenario: Already migrated database
- **WHEN** the stack restarts against a database that already has every migration
- **THEN** no migration is re-applied and the data is preserved

#### Scenario: Failing migration
- **WHEN** a migration fails
- **THEN** the backend does not start and the failure is reported in the migration output

### Requirement: Schema validation at startup
The backend SHALL validate at startup that the database schema matches its persistence mapping and SHALL fail to deploy when it does not.

#### Scenario: Missing table
- **WHEN** the backend is deployed against a database where a mapped table does not exist
- **THEN** the deployment fails with an error naming the missing table
