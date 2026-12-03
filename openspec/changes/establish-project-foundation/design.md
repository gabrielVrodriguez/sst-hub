# Design

## Context

The repository contains documentation only (Blueprint, ADRs, visual guidelines). Constraints that shape the approach:

- Java 8 is a hard requirement for the application, and Java EE 8 (`javax.*`) is the API baseline.
- Developer machines may have newer JDKs as their default `JAVA_HOME`, and may run a local MySQL on port 3306.
- Anyone evaluating the project must be able to run it without installing a JDK, Maven or WildFly.

Motivation is in proposal.md and requirements are in this change's specs. This document covers *how* they are met.

## Goals / Non-Goals

**Goals:**
- Prove the toolchain, both WAR deployments, the datasource, backend→provider SOAP and frontend→backend with the least possible code.
- Establish the hexagonal package layout, the test approach and the frontend component approach that later milestones will repeat.
- Make every environment step explicit, scripted and documented, so it can be reproduced and explained.

**Non-Goals:**
- Business schema and database migrations (introduced with M1).
- SOAP failure handling in business flows (M3); here the SOAP client only calls `ping`.
- CI and remote deployment (M6).

## Decisions

### D1 — Monorepo: root aggregator POM, two WAR modules, npm frontend
Maven produces one artifact per project. ADR-001 requires two WARs, so the repository has two Maven modules, `backend` and `legacy-soap-provider`, under a root `pom.xml` (`sst-hub-parent`, packaging `pom`). The root POM lists the modules, so one command builds both. It also centralizes plugin and dependency versions through `pluginManagement` and `dependencyManagement`, the same role `spring-boot-starter-parent` plays in a Spring Boot build. A single module can still be built with `-pl <module>`.

The frontend lives in the same repository under `frontend/` and is built with npm, outside the Maven reactor.

```
sst-hub/
├── pom.xml                  aggregator / parent
├── backend/                 → sst-hub-backend.war
├── legacy-soap-provider/    → legacy-soap-provider.war
├── frontend/                React + TypeScript (npm)
├── docker/                  Dockerfiles, WildFly CLI scripts, nginx config
├── docker-compose.yml       one-command runtime
└── compose.dev.yaml         development overrides
```

- *Alternative:* two fully separate Maven projects. Rejected because it duplicates versions and plugins with no benefit; the independence that matters is in deployment, not in the build.
- *Alternative:* pnpm. Not needed: npm ships with Node, and evaluators never run the frontend toolchain directly because the frontend is built inside Docker.

### D2 — Build on JDK 8
Maven runs on JDK 8 through the Maven Wrapper (`mvnw`, Maven 3.9.x, which supports Java 8), with `maven.compiler.source/target=1.8`. The `maven-enforcer-plugin` adds two rules:
- `requireJavaVersion [1.8,1.9)` fails the build with an explicit message when another JDK is used;
- `enforceBytecodeVersion` (maximum 52) rejects dependencies compiled for newer Java versions.

Locally, IntelliJ uses JDK 8 as the Project SDK and Maven runner JRE, and the terminal sets `JAVA_HOME` to JDK 8 for this project only. Inside Docker, the build stage image already provides JDK 8.

- *Alternative:* `--release 8` from a newer JDK. Rejected because javac 8 does not accept that flag, and building on the same JDK the platform runs on removes a class of differences. JAX-WS tooling (`wsimport`) was also removed from the JDK in Java 11.
- *Alternative:* Maven toolchains. Rejected because it needs per-machine `toolchains.xml` configuration for no additional guarantee.

### D3 — Java EE 8 APIs with `provided` scope
In Java EE the application server supplies the framework implementations. WildFly 26 provides RESTEasy (JAX-RS), Weld (CDI), Hibernate ORM (JPA), Narayana (JTA), Apache CXF through JBossWS (JAX-WS) and Yasson (JSON-B). The modules compile against `javax:javaee-api:8.0.1` with `provided` scope: the API is available at compile time but is not packaged. WARs stay small and do not carry server libraries that could conflict with the server's own versions in the classloader.

### D4 — One-command runtime with Docker Compose
`docker compose up --build` starts three services:

1. **mysql** — `mysql:8.4` (current LTS; 8.0 reached end of life in April 2026) with database `sst_hub`, an application user, a named volume and a healthcheck. Host port 3307, so it does not conflict with a local MySQL.
2. **wildfly** — a custom image (`docker/wildfly/Dockerfile`), built in two stages:
   - *Build stage* (`maven:3.9-eclipse-temurin-8`): runs `./mvnw package` for both modules with a BuildKit cache mount for `~/.m2`, and copies the MySQL Connector/J jar via `dependency:copy`.
   - *Runtime stage* (`eclipse-temurin:8-jdk`): downloads WildFly 26.1.3.Final from the official release URL, verifies its checksum and runs `docker/wildfly/configure.cli` with `embed-server`. The script registers the driver as a WildFly module (`com.mysql`) and creates `java:jboss/datasources/SstHubDS`. It also sets the webservices `wsdl-host` to the request host so published WSDLs are usable outside the container. It then copies both WARs into `standalone/deployments` and runs as a non-root user.
   - Datasource credentials use WildFly expressions (`${env.SST_DB_USER}`, `${env.SST_DB_PASSWORD}`), resolved at runtime from Compose environment variables. The Compose file supplies synthetic local defaults (`${VAR:-default}`), so no `.env` is needed to run, and `.env.example` documents overrides.
   - The service waits for `mysql` to be healthy (`depends_on: condition: service_healthy`).
3. **frontend** — `frontend/Dockerfile`: a Node build stage, then `nginx:alpine` serving the static build on host port 3000 and proxying `/sst-hub-backend/` to `wildfly:8080`. Browser calls are same-origin, so CORS is not needed.

**Development mode** (`docker compose -f docker-compose.yml -f compose.dev.yaml up`):
- mounts `./.deploy` (gitignored) over `standalone/deployments` and switches the deployment scanner to marker-driven deploys (`SST_AUTO_DEPLOY_ZIPPED=false`): a WAR is (re)deployed when its `<war>.dodeploy` marker appears;
- enables JDWP on port 8787 for IntelliJ remote debugging (`-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=8787`, Java 8 syntax);
- exposes 8080 for the Vite dev server proxy.

A Maven profile `dev-deploy` copies each built WAR into `.deploy` and writes its `.dodeploy` marker (maven-antrun-plugin), so redeploying is `./mvnw package -Pdev-deploy` on any OS or from IntelliJ. The frontend runs with `npm run dev`, proxying to `localhost:8080`.

The driver is registered as a **module** rather than deployed as a jar: that is the standard production practice, and it makes WildFly's modular classloading explicit.

- *Alternative:* a local WildFly configured by PowerShell scripts. Rejected as the primary path because it requires evaluators to install JDK 8 and WildFly and to manage `JAVA_HOME`, and it is not portable. It remains possible, because `configure.cli` is the same script either way.
- *Alternative:* a community WildFly image. Rejected because no maintained official image pairs 26.1.3.Final with JDK 8, and building our own image documents every step.

This decision is recorded as ADR-007.

### D5 — MySQL 8.0 and Connector/J
`mysql:8.4` LTS image and `com.mysql:mysql-connector-j` 8.4.0 (Java 8 compatible). There is no schema in this change; the datasource is validated by the health check.

### D6 — WSDL-first SOAP contract and generated client
The WSDL with an embedded XSD lives at `legacy-soap-provider/src/main/webapp/WEB-INF/wsdl/clinic-result-service.wsdl`, the standard WAR location referenced by `wsdlLocation` (namespace `urn:ssthub:clinic:v1`, document/literal wrapped; each response wraps a single result type so generated methods return values instead of `Holder` parameters). WSDL-first is to SOAP what OpenAPI-first is to REST: the contract is written first and Java types are generated from it.
- **Provider:** `wsimport` (`com.sun.xml.ws:jaxws-maven-plugin` 2.3.x, Java 8 compatible) generates the service endpoint interface and types, which the provider implements with `@WebService(endpointInterface=..., wsdlLocation=...)` over an in-memory synthetic catalog.
- **Backend:** keeps its own versioned copy of the WSDL under `backend/src/main/resources/wsdl/` and generates a client with the same plugin. The endpoint URL is configurable (system property `sst.clinic.endpoint`, defaulting to the same server's provider context), and connect and read timeouts are set through `BindingProvider` request context properties.
- The WSDL is duplicated on purpose. In real integrations the consumer receives the provider's WSDL and versions it independently. A backend test asserts that both copies are identical while the contract stays at v1.
- *Alternative:* code-first (`@WebService` generating the WSDL). Rejected by ADR-004.

### D7 — Health check as the first hexagonal use case
- `application.health.HealthCheckService` aggregates `HealthProbe` implementations (outbound port: `name()`, `check()`) and runs each with a time limit.
- Adapters: `adapters.outbound.persistence.DatabaseHealthProbe` uses `DataSource.getConnection().isValid(timeout)`, and `adapters.outbound.soap.ClinicProviderHealthProbe` calls `ping` with timeouts.
- The inbound adapter `adapters.inbound.rest.HealthResource` (JAX-RS, JSON-B) maps the result to HTTP 200 or 503.
- Probes are injected with CDI `@Inject @Any Instance<HealthProbe>`, so a new probe is added without changing the service (open/closed).
- The per-probe timeout is 3s, keeping the total under 10s.
- *Alternative:* MicroProfile Health. WildFly 26 supports it, but it exposes results on the management interface and would skip the ports/adapters exercise this slice is meant to validate.

### D8 — Context roots and URLs
`finalName` and `jboss-web.xml` pin the context roots `/sst-hub-backend` and `/legacy-soap-provider`; they play the role of `server.servlet.context-path` in Spring Boot, since one WildFly hosts several applications. JAX-RS uses `@ApplicationPath("/api")`, giving `/sst-hub-backend/api/health`. The SOAP endpoint is `/legacy-soap-provider/ClinicResultService`.

### D9 — Frontend: Vite + React + TypeScript with shadcn/ui and Tailwind CSS
- Scaffolding: Vite `react-ts` and `react-router-dom` for routing. Tailwind CSS v4 and shadcn/ui, whose components are copied into `src/components/ui` and owned by the project.
- Theming: the provisional tokens in `visual-guidelines.md` map to shadcn's CSS variables (`--primary`, `--background`, `--border`, `--destructive`, and so on).
- Shell components: shadcn `Sidebar`, `Breadcrumb`, `Badge`, `Alert`, `Card` and `Button`, composed into project components `AppShell`, `PageHeader`, `SectionPanel` and `StatusBadge`.
- HTTP calls live in typed `fetch` clients in `src/api/`.
- Tests: Vitest + Testing Library for components with logic.
- *Alternative:* a fully custom CSS component set. Rejected because shadcn/ui provides accessible primitives (Radix), keyboard support and a mobile-collapsing sidebar, and stays themeable to our identity.
- *Alternative:* MUI or Mantine. Rejected because they impose their own visual language and are harder to align with the guidelines.

### D10 — Tests
- Backend: JUnit 5 (`junit-jupiter` 5.10.x) and Mockito 4.11 (the last line compatible with Java 8) on Surefire 3.x. The health aggregation tests cover all UP, one DOWN, a probe throwing and a probe timing out.
- Provider: unit tests for the catalog and the endpoint implementation, without a server.
- Integration check: `scripts/smoke.ps1` and `scripts/smoke.sh` call the running stack over HTTP (health, WSDL, and a `getExamResult` SOAP envelope).

## Risks / Trade-offs

- [WildFly download during image build] The release URL may be slow or unavailable. → Pin the version and checksum; Docker layer caching avoids repeated downloads.
- [First image build time] The Maven and WildFly layers make the first build take several minutes. → BuildKit cache mounts for `~/.m2`, and dependency resolution is layered before source copying.
- [Bind mounts on Docker Desktop for Windows/macOS] Coarse file timestamps make the timestamp-driven scanner redeploy in a loop (observed during implementation). → Development mode uses marker-driven deploys (`.dodeploy`), which do not depend on timestamps.
- [Local `JAVA_HOME` pointing to a newer JDK] → The enforcer rule fails fast with a clear message, and `docs/setup/` explains how to select JDK 8 for this project only.
- [WildFly 26.1 is no longer maintained] → It is used only as a local compatibility target and is not exposed publicly (Blueprint §9.1).
- [WSDL duplicated in two modules] → An equality test covers it while the contract is v1.
- [Copied shadcn components drift from upstream] → Accepted: the components are owned code and are upgraded deliberately.

## Migration Plan

Not applicable: this is the first delivery. Rollback is `docker compose down -v`.
