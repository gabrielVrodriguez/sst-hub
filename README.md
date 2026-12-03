# SST Hub

SST Hub is an occupational-health workflow application. It coordinates company and employee
records, occupational exams, exam results from an external clinic over SOAP, ASO issuance and
reliable downstream event processing (Transactional Outbox).

It is built on a deliberately legacy-compatible enterprise stack (Java 8, Java EE 8 and WildFly)
using modern engineering practices: hexagonal architecture, WSDL-first integration, automated
tests, containerized runtime and spec-driven development.

## Quick start

Prerequisite: **Docker**.

```sh
docker compose up --build
```

Open **<http://localhost:3000>**. The *Status do sistema* page shows the backend, the database
and the clinic integration as available.

| URL | Description |
|---|---|
| <http://localhost:3000> | Web console |
| <http://localhost:8080/sst-hub-backend/api/health> | Backend health check (REST) |
| <http://localhost:8080/legacy-soap-provider/ClinicResultService?wsdl> | Mock clinic SOAP contract |

Run `scripts/smoke.sh` (or `scripts\smoke.ps1`) to check the running stack.

## Architecture

```mermaid
flowchart LR
    ui["Web console<br/>React · TypeScript · shadcn/ui"] -->|REST| rest
    subgraph backend["sst-hub-backend.war — modular monolith"]
        rest["Inbound adapter<br/>JAX-RS"] --> app["Application<br/>use cases + ports"]
        app --> domain["Domain"]
        app --> persistence["Outbound adapter<br/>persistence (JTA datasource)"]
        app --> soap["Outbound adapter<br/>SOAP client (JAX-WS)"]
    end
    persistence --> db[("MySQL 8.4")]
    soap -->|"WSDL-first contract"| provider["legacy-soap-provider.war<br/>mock clinic"]
```

- **Two WAR deployments** on one WildFly 26.1.3.Final instance. The SOAP provider simulates an
  external legacy system with its own deployment lifecycle
  ([ADR-001](docs/adr/ADR-001-two-war-deployments.md)).
- **Pragmatic hexagonal architecture.** Use cases are framework-free and unit-tested without the
  server; REST, persistence and SOAP live in adapters
  ([ADR-002](docs/adr/ADR-002-hexagonal-architecture.md)).
- **WSDL-first SOAP.** The contract is written first and both sides generate their code from it
  ([ADR-004](docs/adr/ADR-004-wsdl-first-soap.md)).
- **Transactional Outbox** for ASO issuance events
  ([ADR-003](docs/adr/ADR-003-transactional-outbox.md)).
- **Containerized runtime.** Server configuration is code: driver module and datasource are
  applied by a versioned `jboss-cli` script ([ADR-007](docs/adr/ADR-007-containerized-runtime.md)).

## Technology

| Area | Stack |
|---|---|
| Backend | Java 8, Java EE 8 (`javax.*`): JAX-RS, JAX-WS, CDI, JPA, JTA · WildFly 26.1.3.Final · Maven |
| Tests | JUnit 5, Mockito 4 · Vitest, Testing Library · smoke scripts |
| Frontend | React, TypeScript, Vite, Tailwind CSS, shadcn/ui |
| Data | MySQL 8.4 |
| Runtime | Docker Compose (MySQL, WildFly on JDK 8, nginx) |

## Repository layout

```text
pom.xml                  Maven aggregator (build on JDK 8: ./mvnw clean verify)
backend/                 sst-hub-backend.war
legacy-soap-provider/    legacy-soap-provider.war (mock clinic)
frontend/                web console (npm)
docker/                  WildFly image and server configuration script
scripts/                 smoke tests
openspec/                capability specs and change proposals (spec-driven development)
docs/                    ADRs, setup guide, design system, SDD workflow
```

## Development

```sh
./mvnw clean verify                                                  # build + backend tests (JDK 8)
./mvnw package -Pdev-deploy -DskipTests                              # build WARs for development mode
docker compose -f docker-compose.yml -f compose.dev.yaml up --build  # auto-redeploy + remote debug on :8787
cd frontend && npm install && npm run dev                            # console on :5173 with hot reload
```

In development mode, the deployment scanner is marker-driven (`<war>.dodeploy`, written by the `dev-deploy` profile) because bind mounts on
Windows/macOS report coarse timestamps that would otherwise trigger redeploy loops. For IntelliJ
remote debugging, add a *Remote JVM Debug* configuration on `localhost:8787`.

### Building on JDK 8

The Maven build must run on JDK 8; any other JDK fails fast with an explicit message. Keep your
default JDK and point `JAVA_HOME` to JDK 8 for this project only (in IntelliJ: Project SDK = JDK 8
and Maven runner JRE = project JDK).

## Troubleshooting

| Symptom | Cause and fix |
|---|---|
| `SST Hub must be built with JDK 8` | Maven is running on another JDK: set `JAVA_HOME` to JDK 8. |
| Docker API connection error | Docker Desktop is not running. |
| `port is already allocated` (3000, 8080 or 3307) | Override `SST_WEB_PORT`, `SST_HTTP_PORT` or `SST_DB_HOST_PORT` in `.env` (see `.env.example`). |
| `wildfly` stays `unhealthy` | `curl localhost:8080/sst-hub-backend/api/health`: the JSON names the failing dependency; `docker compose logs wildfly` has details. |
| Health reports `database` DOWN | MySQL is unreachable; the connection pool recovers automatically once it is back. |
| Development mode keeps redeploying | Start with both compose files so `SST_AUTO_DEPLOY_ZIPPED=false` is applied. |
| Start from an empty database | `docker compose down -v` removes the MySQL volume. |

## Documentation

- [Product and technical blueprint](PROJECT_BLUEPRINT.md): scope, domain, architecture and roadmap
- [Architecture decision records](docs/adr/)
- [Visual guidelines](docs/design-system/visual-guidelines.md)
- [Spec-driven workflow (OpenSpec)](docs/sdd/openspec-workflow.md) and [capability specs](openspec/specs/)
- [Engineering guidelines for AI-assisted development](CLAUDE.md)

## Roadmap

| Milestone | Scope | Status |
|---|---|---|
| M0 | Foundation: build, runtime, SOAP contract, health check, console shell | Done |
| M1 | Companies and employees | Planned |
| M2 | Occupational exam workflow | Planned |
| M3 | Clinic result integration (SOAP) | Planned |
| M4 | ASO issuance with Transactional Outbox | Planned |
| M5 | Event dispatch, retries and idempotency | Planned |
| M6 | Release readiness (CI, seed data, diagrams) | Planned |
| M7 | Optional: Outbox delivery to SQS (LocalStack) | Optional |

## Boundary

SST Hub is a prototype that uses synthetic data only. It is not a medical system, does not
provide medical assessments and does not implement official eSocial transmission. WildFly 26.1 is
used as a local compatibility target and must not be exposed publicly.
