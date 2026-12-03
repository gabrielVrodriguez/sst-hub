# ADR-008 — Schema migrations as a separate step before deployment

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

From milestone M1 the database schema evolves with the code. Hibernate is configured with
`hbm2ddl.auto=validate`, so the backend refuses to deploy when its mapping does not match the
schema. WildFly starts JPA persistence units during deployment, before any `@Startup` singleton
runs. A migration tool running inside the WAR would therefore start too late: on a fresh database,
schema validation fails before the migration can create the tables.

## Decision

Schema changes are versioned SQL migrations in `backend/src/main/resources/db/migration`
(`V<n>__<description>.sql`), applied by Flyway as a separate, one-shot step before the
application server starts:

- the compose service `db-migrate` runs the official Flyway CLI image (pinned) with the migration
  folder mounted read-only;
- `wildfly` depends on it with `condition: service_completed_successfully`, so a failed migration
  keeps the backend down;
- constraints and indexes carry explicit names, so the persistence adapter can map unique
  violations to fields;
- persistence integration tests apply the same migrations to a Testcontainers MySQL with the
  Flyway Java API (9.22.x, the last Java 8 line).

## Consequences

- The schema is created and validated with two independent guarantees: migrations, then mapping
  validation at deployment.
- This mirrors pipelines that migrate before deploying. Because Flyway runs outside the
  application's JVM, it can be a current version with official MySQL 8.4 support.
- Running the WAR against an un-migrated database fails fast by design. Environments without
  compose must run Flyway (or apply the SQL files) before deploying.
- Migrations are plain SQL: reviewable, and runnable by other tools if needed.

## Alternatives considered

- Flyway inside the WAR (`@Singleton @Startup`) with schema validation disabled: rejected because it
  loses startup validation.
- Hibernate `hbm2ddl=update`: rejected because it is not reviewable or versioned, and is unsafe for
  existing data.
- Liquibase: not needed; SQL migrations are sufficient and simpler to review.
