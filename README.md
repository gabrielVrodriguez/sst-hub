# SST Hub

[![CI](https://github.com/gabrielVrodriguez/sst-hub/actions/workflows/ci.yml/badge.svg)](https://github.com/gabrielVrodriguez/sst-hub/actions/workflows/ci.yml)

SST Hub is an occupational-health (SST) workflow application. It manages companies and employees,
schedules occupational exams, obtains exam results from an external clinic over **SOAP**, issues
the **ASO** (Atestado de Saúde Ocupacional) and delivers an integration event to a downstream
system (a simulated eSocial S-2220 receiver) through a **Transactional Outbox** with bounded
retries and idempotent consumption.

It runs on a deliberately legacy-compatible enterprise stack (Java 8, Java EE 8 `javax.*`,
WildFly 26.1.3) using modern engineering practices: hexagonal architecture, WSDL-first
integration, Flyway migrations, tests against a real MySQL, a containerized runtime, CI and
spec-driven development with OpenSpec.

> Synthetic data only. See [Boundary](#boundary).

## Demo

> **Video:** _coming soon_ (a 5–7 minute walkthrough of the flow below).

The [demo script](docs/demo.md) reproduces the walkthrough step by step from a clean clone:
1. Schedule an exam.
2. Fetch the clinic result over SOAP, including the failure modes.
3. Issue the ASO.
4. Watch its event being delivered, retried, failed, retried manually and deduplicated.

## Quick start

Prerequisite: **Docker** (nothing else is needed to run it).

```sh
docker compose up --build                       # MySQL, migrations, WildFly (both WARs), console
docker compose --profile seed run --rm seed     # optional: synthetic data through the API
```

Open **<http://localhost:3000>**: the *Visão geral* page shows the seeded companies, employees,
exams in every status, ASOs and delivered integration events. Without the seed, the system starts
empty; *Ver demonstração* (sidebar footer) shows a read-only synthetic dataset entirely in the
browser, with a banner and one click to leave it.

| URL | Description |
|---|---|
| <http://localhost:3000> | Web console (pt-BR) |
| <http://localhost:8080/sst-hub-backend/api/health> | Backend health (database and clinic) |
| <http://localhost:8080/legacy-soap-provider/ClinicResultService?wsdl> | Mock clinic SOAP contract |

Check a running stack with `scripts/smoke.sh` (or `scripts\smoke.ps1` on Windows). The script
covers every flow end to end and is safe to rerun.

## What it does

```mermaid
flowchart LR
    A["Company and employee<br/>registry"] --> B["Schedule exam"]
    B --> C["Register as performed"]
    C --> D["Fetch result from the clinic<br/>(SOAP)"]
    D -->|"FIT / UNFIT"| E["Exam completed"]
    E --> F["Issue ASO<br/>+ outbox event (one transaction)"]
    F --> G["Dispatcher delivers the event<br/>to the S-2220 receiver"]
```

| Area | Highlights |
|---|---|
| Registry | Companies with **alphanumeric CNPJ** (2026 format) and employees with CPF validation, masked CPF in lists, server-side search |
| Exams | State machine (scheduled → awaiting result → completed / cancelled) with history, **one open exam per type** enforced by MySQL, **optimistic concurrency** on every action |
| Clinic integration | WSDL-first SOAP client behind a port; the SOAP call runs **outside the database transaction**; failures (unknown reference, timeout, malformed answer) map to 422 / 503 / 502 and are logged per exam |
| ASO | Issued only for completed exams, **one per exam** (unique constraint), an immutable snapshot of what it attests |
| Integration | **Transactional Outbox**, EJB-timer dispatcher with `FOR UPDATE SKIP LOCKED` claiming, lease and fencing, 5 attempts with exponential backoff, observable `FAILED` with manual retry, **idempotent receiver** |
| Console | React + shadcn/ui, pt-BR, light and dark themes, usable from 375 px, statuses always with text and icon, and a read-only **demo mode** with synthetic data (no backend writes) |

## Architecture

### Deployment

```mermaid
flowchart LR
    browser(["Browser"]) -->|":3000"| nginx
    subgraph compose["Docker Compose"]
        nginx["frontend<br/>nginx · React build"] -->|"/sst-hub-backend → :8080"| wildfly
        subgraph wildfly["wildfly · WildFly 26.1.3 on JDK 8"]
            backend["sst-hub-backend.war<br/>REST · domain · JPA · SOAP client · outbox"]
            provider["legacy-soap-provider.war<br/>mock clinic (SOAP)"]
            backend -->|"SOAP over HTTP<br/>2 s timeouts"| provider
        end
        migrate["db-migrate<br/>Flyway (one-shot)"] --> mysql[("mysql<br/>MySQL 8.4")]
        backend -->|"JTA datasource"| mysql
        seed["seed (profile)<br/>curl → REST API"] -.-> backend
    end
```

- **Two WARs, one server.** The SOAP provider plays an external legacy system with its own
  deployment lifecycle ([ADR-001](docs/adr/ADR-001-two-war-deployments.md)).
- **Migrations before deployment.** Flyway applies the versioned SQL first, then Hibernate only
  validates the mapping ([ADR-008](docs/adr/ADR-008-schema-migrations.md)).
- **Server configuration as code.** The driver module, datasource and deployment scanner are
  applied by a versioned `jboss-cli` script ([ADR-007](docs/adr/ADR-007-containerized-runtime.md)).

### Inside the backend: pragmatic hexagonal architecture

```mermaid
flowchart TB
    subgraph inbound["Inbound adapters"]
        rest["JAX-RS resources<br/>validation · error mappers"]
        timer["EJB timer<br/>outbox dispatch"]
    end
    subgraph application["Application"]
        services["ExamService · ExamResultService<br/>AsoService · OutboxDispatcher"]
        ports{{"Ports: repositories · ClinicResultGateway<br/>Outbox · OutboxDispatchStore · IntegrationEventPublisher"}}
    end
    domain["Domain (no javax.*)<br/>OccupationalExam · ExamResult · Aso · Cnpj · Cpf"]
    subgraph outbound["Outbound adapters"]
        jpa["JPA / MySQL"]
        soap["SOAP client<br/>(anti-corruption layer)"]
        receiver["Simulated S-2220 receiver"]
    end
    rest --> services
    timer --> services
    services --> domain
    services --> ports
    jpa -. implements .-> ports
    soap -. implements .-> ports
    receiver -. implements .-> ports
```

- Domain code has no framework imports. Use cases depend on ports and are unit-tested with
  Mockito; adapters are tested against real infrastructure (MySQL via Testcontainers, an
  in-process SOAP endpoint) ([ADR-002](docs/adr/ADR-002-hexagonal-architecture.md)).
- Generated SOAP types never leave the SOAP adapter
  ([ADR-004](docs/adr/ADR-004-wsdl-first-soap.md)).

### Exam lifecycle

```mermaid
stateDiagram-v2
    [*] --> SCHEDULED: schedule
    SCHEDULED --> SCHEDULED: reschedule
    SCHEDULED --> RESULT_PENDING: register as performed
    RESULT_PENDING --> COMPLETED: clinic result recorded
    SCHEDULED --> CANCELLED: cancel (reason)
    RESULT_PENDING --> CANCELLED: cancel (reason)
    COMPLETED --> [*]
    CANCELLED --> [*]
```

Each action is a domain method that records its own history entry. A disallowed action returns
409 `INVALID_STATE_TRANSITION`, and a stale version returns 409 `CONCURRENT_MODIFICATION`.

### Fetching the clinic result

```mermaid
sequenceDiagram
    autonumber
    participant UI as Console
    participant S as ExamResultService<br/>(no transaction)
    participant C as SOAP clinic
    participant E as ExamService<br/>(own transaction)
    participant L as Request log<br/>(REQUIRES_NEW)
    UI->>S: POST /exams/{id}/request-result {version}
    S->>S: check status, reference and version
    S->>C: getExamResult(reference)
    alt completed result
        C-->>S: FIT / UNFIT
        S->>E: recordResult(version re-checked)
        E-->>S: exam COMPLETED
    else pending / unknown / timeout / malformed
        C-->>S: pending or failure
    end
    S->>L: log outcome, duration and summary
    S-->>UI: 200 COMPLETED or PENDING · 422 / 503 / 502
```

No database transaction or connection is held while waiting for the clinic. The log survives
failures, which are exactly the requests worth tracing.

### ASO issuance and event delivery (Transactional Outbox)

```mermaid
sequenceDiagram
    autonumber
    participant UI as Console
    participant A as AsoService
    participant DB as MySQL
    participant T as Dispatcher (EJB timer, every 2 s)
    participant R as S-2220 receiver (idempotent)
    UI->>A: POST /exams/{id}/aso
    rect rgb(235, 245, 240)
    note over A,DB: one JTA transaction
    A->>DB: INSERT aso (unique per exam)
    A->>DB: INSERT outbox_event (PENDING, event id)
    end
    A-->>UI: 201 ASO + event PENDING
    T->>DB: claim due events (FOR UPDATE SKIP LOCKED, 60 s lease)
    T->>R: deliver (outside any transaction)
    alt acknowledged
        T->>DB: PROCESSED (only if still this attempt)
    else failed
        T->>DB: retry in 2, 4, 8, 16 s · FAILED after 5 attempts
    end
    R->>R: one receipt per event id (duplicates only counted)
```

- **Why an outbox:** a database commit and a remote publish cannot be one atomic operation.
  Publishing after commit can lose the event; publishing before can announce an ASO that is
  rolled back ([ADR-003](docs/adr/ADR-003-transactional-outbox.md)).
- **Safe with several nodes:** `SKIP LOCKED` partitions the work, the lease recovers events of a
  crashed node, and the attempt number fences stale updates
  ([ADR-009](docs/adr/ADR-009-outbox-dispatcher.md)).
- **At-least-once:** the receiver deduplicates by event id. The console can switch it to
  *Indisponível* or *Confirmação perdida* to demonstrate retries and duplicates.

## Key decisions

| Decision | Why | Record |
|---|---|---|
| Two WARs on one WildFly | Keep the simulated legacy system independently deployable | [ADR-001](docs/adr/ADR-001-two-war-deployments.md) |
| Modular monolith, pragmatic hexagonal | Testable use cases, replaceable infrastructure, no microservice overhead | [ADR-002](docs/adr/ADR-002-hexagonal-architecture.md) |
| Transactional Outbox | Atomic business change plus event, at-least-once delivery | [ADR-003](docs/adr/ADR-003-transactional-outbox.md) |
| WSDL-first SOAP | The contract is explicit, versioned and reviewable | [ADR-004](docs/adr/ADR-004-wsdl-first-soap.md) |
| Own visual identity | Enterprise console without copying third-party products | [ADR-005](docs/adr/ADR-005-visual-direction.md) |
| OpenSpec SDD | Specs, design and tasks before code; one change per milestone | [ADR-006](docs/adr/ADR-006-openspec-sdd.md) |
| Docker Compose runtime | One command to run; server configuration as code | [ADR-007](docs/adr/ADR-007-containerized-runtime.md) |
| Flyway outside the WAR | Schema migrated before Hibernate validates it | [ADR-008](docs/adr/ADR-008-schema-migrations.md) |
| EJB timer + `SKIP LOCKED` dispatcher | Standard Java EE scheduling, safe claiming without extra infrastructure | [ADR-009](docs/adr/ADR-009-outbox-dispatcher.md) |

## REST API

Base path: `/sst-hub-backend/api`. JSON in UTF-8. Errors use one body,
`{code, message, fieldErrors}`, with messages in pt-BR.

| Resource | Endpoints |
|---|---|
| Health | `GET /health` |
| Companies | `POST /companies` · `GET /companies?q=&page=&size=` · `GET`/`PUT /companies/{id}` |
| Employees | `POST /employees` · `GET /employees?companyId=&q=` · `GET`/`PUT /employees/{id}` |
| Exams | `POST /exams` · `GET /exams?employeeId=&companyId=&status=&type=` · `GET /exams/{id}` |
| Exam actions (send `version`) | `POST /exams/{id}/performed` · `/reschedule` · `/cancel` · `/request-result` · `PUT /exams/{id}/clinic-reference` |
| ASOs | `POST /exams/{id}/aso` · `GET /asos?companyId=&employeeId=&conclusion=` · `GET /asos/{id}` |
| Outbox | `GET /outbox?status=` · `GET /outbox/summary` · `POST /outbox/{eventId}/retry` · `GET`/`PUT /outbox/target` |

| Code | HTTP | Meaning |
|---|---|---|
| `VALIDATION_ERROR` | 400 | Invalid fields (all reported at once) |
| `NOT_FOUND` | 404 | Unknown resource |
| `CONFLICT` | 409 | Duplicate (CNPJ, CPF, open exam, clinic reference, ASO) |
| `INVALID_STATE_TRANSITION` | 409 | Action not allowed in the current status |
| `CONCURRENT_MODIFICATION` | 409 | The resource changed since the client loaded it |
| `CLINIC_REFERENCE_NOT_FOUND` | 422 | The clinic does not know the reference |
| `CLINIC_UNAVAILABLE` | 503 | The clinic did not answer in time |
| `CLINIC_INVALID_RESPONSE` | 502 | The clinic answered something invalid |

### Simulated systems

- **Clinic (SOAP).**
  - Fixed references: `CLN-1001` (fit), `CLN-1002` (unfit) and `CLN-1003` (pending).
  - Any `SIM-<id>-FIT|UNFIT|PENDING|SLOW|INVALID` reference answers deterministically: `SLOW` exceeds the 2 s timeout, and `INVALID` has no conclusion.
- **S-2220 receiver.** `PUT /outbox/target {"mode": "NORMAL" | "UNAVAILABLE" | "ACK_LOST"}`, also available from the *Integração* page.

## Testing

| Layer | What | How |
|---|---|---|
| Domain | State machine, documents (CPF, alphanumeric CNPJ), ASO rules | JUnit 5 |
| Application | Use cases, transaction boundaries, retry policy, dispatcher outcomes | JUnit 5 + Mockito |
| SOAP adapter | Mapping, faults, timeouts, malformed answers over real HTTP | In-process `javax.xml.ws.Endpoint` |
| Persistence | Production migrations, constraints, atomic ASO + event rollback, `SKIP LOCKED` concurrent claims, lease and fencing, idempotent receiver | MySQL 8.4 via Testcontainers (`*IT`) |
| Provider | Synthetic catalog and simulated references | JUnit 5 |
| Console | Pages, forms, error and status handling | Vitest + Testing Library |
| Running stack | Every flow end to end, rerunnable | `scripts/smoke.sh` / `smoke.ps1` |

Current suite: 187 backend unit tests, 39 MySQL integration tests, 14 provider tests and 99
console tests. CI runs all of them on every push and pull request.

## Development

```sh
./mvnw clean verify                                                  # build + unit + MySQL ITs (JDK 8, Docker)
./mvnw clean verify -DskipITs                                        # without the integration tests
./mvnw package -Pdev-deploy -DskipTests                              # (re)deploy WARs to the dev stack
docker compose -f docker-compose.yml -f compose.dev.yaml up --build  # auto-redeploy + remote debug on :8787
docker compose run --rm db-migrate info                              # migration status
cd frontend && npm install && npm run dev                            # console on :5173 with hot reload
openspec validate --all --strict                                     # specs and change proposals
```

- **JDK 8 only.** The Maven build must run on JDK 8, and any other JDK fails fast with an explicit message. Keep your default JDK and point `JAVA_HOME` to JDK 8 for this project (in IntelliJ: Project SDK = JDK 8, Maven runner JRE = project JDK).
- **Development mode.** The deployment scanner is marker-driven (`<war>.dodeploy`, written by the `dev-deploy` profile), because bind mounts on Windows and macOS report coarse timestamps that would otherwise trigger redeploy loops.
- **Remote debugging.** In IntelliJ, add a *Remote JVM Debug* configuration on `localhost:8787`.

## Troubleshooting

| Symptom | Cause and fix |
|---|---|
| `SST Hub must be built with JDK 8` | Maven is running on another JDK: set `JAVA_HOME` to JDK 8. |
| Docker API connection error | Docker Desktop is not running. |
| `port is already allocated` (3000, 8080 or 3307) | Override `SST_WEB_PORT`, `SST_HTTP_PORT` or `SST_DB_HOST_PORT` in `.env` (see `.env.example`). |
| `wildfly` stays `unhealthy` | `curl localhost:8080/sst-hub-backend/api/health`: the JSON names the failing dependency; `docker compose logs wildfly` has details. |
| Health reports `database` DOWN | MySQL is unreachable; the connection pool recovers automatically once it is back. |
| Development mode keeps redeploying | Start with both compose files so `SST_AUTO_DEPLOY_ZIPPED=false` is applied. |
| Integration events stay *Pendente* or end *Falhou* | The simulated receiver may be in *Indisponível*: switch it to *Normal* on the *Integração* page and use *Reprocessar*. |
| Start from an empty database | `docker compose down -v` removes the MySQL volume; rerun the seed if needed. |

## Repository layout

```text
pom.xml                  Maven aggregator (build on JDK 8)
backend/                 sst-hub-backend.war: domain, application, adapters (REST, JPA, SOAP, outbox)
  src/main/resources/db/migration/   Flyway migrations V1–V6
legacy-soap-provider/    legacy-soap-provider.war: mock clinic (WSDL-first)
frontend/                web console (React, Vite, shadcn/ui; Dockerfile + nginx.conf)
docker/wildfly/          WildFly image and jboss-cli configuration
scripts/                 smoke tests, seed data, mobile viewport check
openspec/                capability specs and change proposals (spec-driven development)
docs/                    ADRs, demo script, design system, SDD workflow
.github/workflows/       CI
```

## Documentation

- [Demo script](docs/demo.md)
- [Product and technical blueprint](PROJECT_BLUEPRINT.md): scope, domain, architecture and roadmap
- [Architecture decision records](docs/adr/)
- [Capability specs](openspec/specs/) and the [spec-driven workflow](docs/sdd/openspec-workflow.md)
- [Visual guidelines](docs/design-system/visual-guidelines.md)
- [Engineering guidelines for AI-assisted development](CLAUDE.md)

## Roadmap

| Milestone | Scope | Status |
|---|---|---|
| M0 | Foundation: build, runtime, SOAP contract, health check, console shell | Done |
| M1 | Companies and employees | Done |
| M2 | Occupational exam workflow | Done |
| M3 | Clinic result integration (SOAP) | Done |
| M4 | ASO issuance with Transactional Outbox | Done |
| M5 | Event dispatch, retries and idempotency | Done |
| M6 | Release readiness (seed data, overview, CI, documentation) | Done |
| M7 | Optional: outbox delivery to SQS (LocalStack) behind the same port | Optional |

## Boundary

SST Hub is a prototype that uses synthetic data only. It is not a medical system, does not
provide medical assessments, does not compute aptitude (it stores the clinic's conclusion) and
does not implement official eSocial layouts or transmission. WildFly 26.1 is used as a local
compatibility target and must not be exposed publicly.
