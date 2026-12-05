# CLAUDE.md — SST Hub

## Project identity

SST Hub is an independent occupational-health workflow application. It
manages companies, employees, occupational exams, synthetic exam
results, ASO issuance and a local integration-event workflow.

Treat the repository as a standalone software product. Keep project
documentation focused on product requirements, architecture,
implementation and operations.

## Language

All repository content is written in English: code, comments, OpenSpec
artifacts, ADRs, documentation, commit messages and PR descriptions.
Brazilian domain terms (ASO, eSocial, PCMSO) keep their original form.

Exception: user-facing text is Brazilian Portuguese (`pt-BR`), because the product targets
Brazilian occupational-health workflows. This covers the UI and the API messages that the UI
displays (validation, conflict and not-found messages). Code identifiers remain in English.

Exception: `README.md` is written in Brazilian Portuguese, as the project's front page for its
Brazilian audience. Everything else under `docs/`, the specs and the ADRs stays in English.

## Technology baseline

-   Java 8 for source, bytecode and build: Maven runs on JDK 8 through
    the Maven Wrapper, and the enforcer rejects other JDKs.
-   Java EE 8 using `javax.*` APIs with `provided` scope; WildFly
    26.1.3.Final supplies the implementations.
-   JAX-RS (REST), JAX-WS (SOAP, WSDL-first), CDI, JPA, JTA, Bean
    Validation, JSON-B.
-   MySQL 8.4 (LTS).
-   Backend tests: JUnit 5 and Mockito 4.x (the last Java 8-compatible
    line).
-   Frontend: React, TypeScript, Vite, Tailwind CSS and shadcn/ui
    themed with project tokens; tests with Vitest and Testing Library;
    npm.
-   Runtime: Docker Compose (MySQL, WildFly on JDK 8, nginx-served
    frontend). See ADR-007.

Never introduce Java 9+ language features or APIs, `jakarta.*` imports,
Spring Boot, or dependencies that are not Java 8 compatible. Explain
and verify every new dependency before adding it.

## Repository layout

``` text
pom.xml                  Maven aggregator/parent
backend/                 sst-hub-backend.war (REST, domain, persistence, SOAP client, Outbox)
backend/src/main/resources/db/migration/   versioned SQL migrations (Flyway, ADR-008)
legacy-soap-provider/    legacy-soap-provider.war (mock clinic SOAP provider)
frontend/                web console (Dockerfile + nginx.conf for the runtime image)
docker/wildfly/          WildFly image and configure.cli (driver module, datasource, scanner)
scripts/                 smoke tests (smoke.sh, smoke.ps1), seed.sh and check-viewport.mjs
openspec/                specs (current behavior) and changes (proposals, designs, tasks)
docs/adr/                architecture decision records
docs/demo.md             reproducible demo script (on the seed data)
.github/workflows/       CI (backend verify with ITs, frontend lint/test/build, OpenSpec)
docs/design-system/      visual guidelines (frontend source of truth)
```

## Commands

``` text
docker compose up --build                                  run the full stack (console :3000, API :8080, MySQL :3307)
docker compose -f docker-compose.yml -f compose.dev.yaml up --build   development mode (redeploy + JDWP on :8787)
./mvnw clean verify                                        build, unit tests and MySQL integration tests (JDK 8 + Docker)
./mvnw clean verify -DskipITs                              same without the Testcontainers integration tests
docker compose run --rm db-migrate info                    migration status (db-migrate applies migrations on `up`)
./mvnw package -Pdev-deploy -DskipTests                    (re)deploy WARs to the development stack
scripts/smoke.sh | scripts\smoke.ps1                       smoke test the running stack
docker compose --profile seed run --rm seed                synthetic seed data through the API (idempotent)
cd frontend && npm run dev | npm test | npm run build      frontend workflow
node scripts/check-viewport.mjs <outDir> 375 <url>...      mobile layout check (device emulation, no overflow)
openspec validate --strict                                 validate specs and changes
```

See the README for troubleshooting.

The mock clinic answers the fixed references `CLN-1001` (fit), `CLN-1002`
(unfit) and `CLN-1003` (pending), and simulated references
`SIM-<id>-FIT|UNFIT|PENDING|SLOW|INVALID` (`<id>`: 1–20 letters or digits;
`SLOW` answers after 5 s, beyond the client's 2 s read timeout; `INVALID`
omits the conclusion). Any other reference is unknown. Use a unique `<id>`
per exam, because clinic references are unique.

The simulated S-2220 integration target is switched through
`PUT /api/outbox/target` (or the Integração page): `NORMAL`, `UNAVAILABLE`
(every delivery fails, events retry and end `FAILED`) and `ACK_LOST` (the
first delivery is applied but reported failed, so the retry arrives as a
duplicate that the target ignores). The mode lives in memory and resets to
`NORMAL` on redeploy.
On Windows Git Bash, prefix `docker compose exec ... /opt/...` commands with
`MSYS_NO_PATHCONV=1` so container paths are not rewritten.

## Architecture rules

1.  Keep the backend a modular monolith with pragmatic Hexagonal
    Architecture (ADR-002).
2.  Domain code must not depend on REST, SOAP, JPA, CDI or WildFly
    APIs (no `javax.*` imports in `domain`).
3.  Application use cases depend on domain types and ports. Application
    services may use the CDI scope and `javax.transaction.Transactional`
    annotations (transaction boundary), never JPA, JAX-RS or WildFly APIs.
    Use a CDI producer in `infrastructure.config` when wiring needs
    container resources.
4.  Infrastructure adapters implement ports; domain code never calls
    infrastructure directly.
5.  Keep SOAP request/response classes at the SOAP adapter boundary.
6.  Map persistence models at the persistence boundary.
7.  Use transactions for business operations that must be atomic. ASO
    issuance and Outbox event creation must be atomic (ADR-003): the
    service saves the aggregate and appends the event through the
    `Outbox` port in the same JTA transaction; never publish to an
    external system inside or right after a business transaction.
    Integration events get their id once, when created, and their
    payload carries identifiers and codes only (no names or documents).
    An issued ASO is an immutable snapshot of what it attests.
8.  The schema is owned by Flyway migrations (ADR-008): never rely on
    `hbm2ddl` to create or update tables; name constraints explicitly.
9.  Validate request shape at the REST boundary (Bean Validation, explicit
    `RequestValidator`, custom constraints delegating to domain rules) and
    keep invariants in the domain. Errors use the shared body
    `{code, message, fieldErrors}`.
10. Aggregates with a lifecycle (e.g. `OccupationalExam`) expose one
    domain method per business action, never a status setter; each
    transition records its own history entry, and a disallowed action
    raises `InvalidStateTransitionException` (409
    `INVALID_STATE_TRANSITION`).
11. User-driven changes to such aggregates use optimistic concurrency:
    JPA `@Version` plus the version the client loaded, sent with every
    action (409 `CONCURRENT_MODIFICATION`).
12. Enforce state-dependent uniqueness in MySQL with a stored generated
    column and a unique index (no partial indexes in MySQL), and keep a
    service pre-check only for a precise message.
13. Event processing must be idempotent. The outbox dispatcher (ADR-009,
    EJB timer) claims due events in a short transaction with
    `FOR UPDATE SKIP LOCKED` and a lease, delivers outside any transaction,
    and records each outcome with an update fenced by the attempt number.
    Retries are bounded (5 attempts, exponential backoff) and end in an
    observable `FAILED` that only a user can requeue. Delivery is
    at-least-once, so consumers deduplicate by event id.
14. Never hold a database transaction across a remote call. The clinic
    orchestration runs with `@Transactional(NOT_SUPPORTED)`, records the
    outcome in its own transaction that re-checks the exam version, and
    writes the clinic request log with `REQUIRES_NEW` so failed attempts
    stay traceable. Transactional methods called from the same class are
    not intercepted (CDI proxies), so each boundary lives in its own bean.
15. External-system failures are translated at the adapter (anti-corruption
    layer) into application exceptions: unknown reference 422
    `CLINIC_REFERENCE_NOT_FOUND`, unavailable or timed out 503
    `CLINIC_UNAVAILABLE`, malformed answer 502 `CLINIC_INVALID_RESPONSE`.
    User messages never carry hosts, payloads or stack details; the
    request log keeps a short technical summary without personal data.
16. Do not add design patterns for decoration. Each abstraction must
    solve a real problem.

## Frontend rules

-   `docs/design-system/visual-guidelines.md` is the visual source of
    truth; project tokens are mapped to shadcn/ui theme variables.
-   Compose shadcn/ui primitives into reusable project components
    (`AppShell`, `PageHeader`, `SectionPanel`, `StatusBadge`,
    `DataTable`, form fields) instead of styling each screen ad hoc.
-   Prefer compact, information-dense enterprise layouts with clear
    hierarchy; never communicate status through color alone.
-   Desktop-first and fully usable on mobile from 375px wide; keyboard
    operable. Verify every UI change at 375px and 1366px. The shell has
    no desktop top bar (the brand mark toggles the sidebar); phones keep
    a minimal bar to open the drawer. On mobile, forms
    use a single column and data tables scroll horizontally or switch to an
    explicitly designed compact layout.
-   Record pages (company, employee, exam, ASO) use `RecordHeader` and,
    when long, `SectionNav` (ADR-010). Teal identity: `primary` for
    actions, `title` for titles, `brand` only for the mark and wordmark.
-   Never use native browser controls for choices or dates: use
    `SegmentedControl` for two to four exclusive options, `SelectField`
    (Radix select) for longer fixed lists, a combobox with
    server-side search for large sets (companies, employees) and
    `DatePicker` (typed dd/mm/aaaa or a pt-BR calendar, ISO values).
    Status values always use their badge components (text plus icon).
-   Light and dark themes (default: follow the system). Colors come only
    from tokens (`src/index.css`); verify UI changes in both themes.
-   Demo mode is frontend-only and read-only: `apiRequest` answers from
    `src/demo` fixtures and refuses writes (`DEMO_READ_ONLY`). When an
    API response changes, update the fixtures in the same change.
-   Do not copy third-party logos, proprietary icons, text,
    illustrations or exact screen compositions.

## SDD workflow — OpenSpec

OpenSpec is the single SDD workflow (ADR-006). Each roadmap milestone
(Blueprint §17) is one OpenSpec change that delivers backend behavior,
tests and the frontend screens that expose it.

1.  Before proposing: read `PROJECT_BLUEPRINT.md`, the relevant ADRs,
    `openspec/config.yaml` and the existing specs
    (`openspec list --specs`).
2.  Propose with `/openspec-propose`; specs describe observable behavior
    only; environment setup belongs in tasks and the README.
3.  Do not implement until the project owner approves the proposal,
    specs, design and tasks.
4.  Implement with `/openspec-apply-change`, one task at a time, running
    each task's verification before checking it off.
5.  Never silently modify accepted specs or ADRs to make an
    implementation look correct; propose a change instead.
6.  Archive with `/openspec-archive-change` only after acceptance and
    successful verification.

## Git workflow — Gitflow and Conventional Commits

-   `main` holds released versions only, each tagged `vX.Y.Z`;
    `develop` is the integration branch.
-   Work happens on `feature/<short-description>` branches from
    `develop`, merged back with `--no-ff`. One milestone corresponds to
    one feature branch.
-   Releases go through `release/<version>` (merged into `main` and
    `develop`, then tagged). Urgent fixes use `hotfix/<version>` from
    `main`.
-   Each completed milestone is a minor release (`v0.1.0` for M0, and so
    on).
-   Commit in small phases, at least one commit per task group, using
    `type(scope): description` (imperative, lowercase). Types: `feat`,
    `fix`, `test`, `refactor`, `docs`, `build`, `ci`, `chore`, `perf`,
    `style`. Scopes: `backend`, `provider`, `frontend`, `docker`,
    `build`, `adr`, `openspec`, `docs`.
-   Before every commit, inspect `git status` and the diff for unrelated
    changes, generated output, secrets and private files.
-   Never push, merge into `main`/`develop`, create remote PRs, or run
    destructive Git commands without explicit owner approval.

## Code quality and testing

-   CI (`.github/workflows/ci.yml`) runs the same commands as above on
    every push and pull request; keep it green and keep the two in sync.
-   Seed and demo data go through the public API (`scripts/seed.sh`),
    never through SQL inserts, and stay idempotent.

-   Readable, explicit Java 8 code with meaningful names and small
    methods.
-   Validate input at system boundaries; keep business invariants in
    the domain/application layers.
-   Handle SOAP faults, timeouts and malformed responses explicitly;
    never swallow exceptions.
-   Do not log secrets or unnecessary personal information.
-   Persistence adapters are covered by `*IT` tests against MySQL 8.4
    (Testcontainers) using the production migrations.
-   Test priorities: exam lifecycle transitions, result validation, ASO
    issuance rules, duplicate issuance prevention, atomic ASO + Outbox
    persistence, event idempotency and retries, SOAP mapping and
    failure handling.
-   Never weaken or delete a test to make the build pass. Explain a
    failing test before changing its expectation.
-   Never report tests as passing unless they were executed and passed.

## Privacy and repository boundaries

-   Synthetic data only. Never add real employee, medical, personal or
    customer information.
-   Never commit credentials, tokens, passwords, private keys or
    machine-specific configuration; use example files with synthetic
    values.
-   `.private/` is a local-only workspace excluded from version control.
    Do not reference or copy its contents into the repository, commit
    messages, branch names or PR descriptions.

## Keeping this file current

This file reflects the current state of the project. When a change
alters the stack, commands, layout, workflow or rules described here,
update this file in the same feature branch.

## Completion report

At the end of a task, report: what changed, which OpenSpec change/task
it satisfies, commands and tests executed with their results, known
limitations and any decision required from the owner.
