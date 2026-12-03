# Tasks

Branch: `feature/project-foundation` (from `develop`). Commit at least once per task group, following Conventional Commits.

## 1. Maven build and Java 8 compatibility

- [x] 1.1 Create the root aggregator `pom.xml` (`sst-hub-parent`) with source/target 1.8, pinned plugin versions (compiler, surefire, war, enforcer, dependency), `dependencyManagement` (javaee-api 8.0.1 provided, JUnit 5.10.x, Mockito 4.11) and enforcer rules `requireJavaVersion [1.8,1.9)` and `enforceBytecodeVersion` (max 52); verify `./mvnw validate` passes on JDK 8 and fails with the explicit message on JDK 21
- [x] 1.2 Add the Maven Wrapper pinned to Maven 3.9.x and verify `./mvnw -v` reports Java 1.8
- [x] 1.3 Create the `backend` and `legacy-soap-provider` modules (packaging `war`, `finalName`, `jboss-web.xml` context roots); verify `./mvnw clean package` produces both WARs and `./mvnw -pl legacy-soap-provider package` produces only the provider WAR
- [x] 1.4 Verify compatibility guarantees: `javap -v` on a compiled class shows `major version: 52`; a temporary Java 9+ API usage (e.g. `List.of`) breaks the build; remove the temporary code

## 2. Mock clinic SOAP provider (WSDL-first)

- [x] 2.1 Write `clinic-result-service.wsdl` with embedded XSD (`urn:ssthub:clinic:v1`; operations `ping` and `getExamResult`; fault `ClinicReferenceNotFound`) and configure `wsimport` in the provider; verify `./mvnw -pl legacy-soap-provider generate-sources` generates the contract classes
- [x] 2.2 Implement the synthetic catalog (fit, unfit, pending references) and the `@WebService` endpoint; verify with unit tests covering every scenario of the `clinic-result-service` spec, including the unknown-reference fault

## 3. Backend health check (hexagonal slice)

- [x] 3.1 Create the package layout `com.ssthub.{domain,application,adapters.inbound.rest,adapters.outbound.persistence,adapters.outbound.soap}` and the JAX-RS application (`@ApplicationPath("/api")`); verify the module builds
- [x] 3.2 Implement `HealthProbe` (port) and `HealthCheckService` (per-probe timeout and aggregation) with JUnit 5 + Mockito tests (all UP; one DOWN; probe throwing; probe timing out); verify with `./mvnw -pl backend test`
- [x] 3.3 Implement `HealthResource` (200/503 mapping, JSON-B) and `DatabaseHealthProbe` over `java:jboss/datasources/SstHubDS`; verify the resource mapping with unit tests
- [x] 3.4 Copy the WSDL into the backend, generate the client with `wsimport`, implement `ClinicProviderHealthProbe` (configurable endpoint, connect and read timeouts) and the WSDL copies equality test; verify with `./mvnw verify`

## 4. Container runtime

- [x] 4.1 Create `docker/wildfly/configure.cli` (driver module `com.mysql`, datasource `SstHubDS` with `${env.*}` credential expressions) and `docker/wildfly/Dockerfile` (Maven build stage on JDK 8 with cache mount; runtime stage on `eclipse-temurin:8-jdk` with checksum-verified WildFly 26.1.3.Final, embedded CLI configuration, both WARs, non-root user); verify `docker build` succeeds and the boot log shows Java `1.8.0`
- [x] 4.2 Create `docker-compose.yml` (mysql with healthcheck and host port 3307, wildfly depending on healthy mysql, synthetic defaults) and `.env.example`; verify `docker compose up --build` deploys both WARs and that `GET http://localhost:8080/sst-hub-backend/api/health` returns 200 with everything `UP`
- [x] 4.3 Verify failure behavior against the running stack: after `undeploy` of the provider, health returns 503 with `clinicProvider` `DOWN` while the backend still responds; with mysql stopped, `database` is `DOWN`; the WSDL is reachable at `/legacy-soap-provider/ClinicResultService?wsdl`
- [x] 4.4 Create `compose.dev.yaml` (`.deploy` bind mount, JDWP on 8787, port 8080) and the Maven profile `dev-deploy`; verify that `./mvnw package -Pdev-deploy` triggers a redeploy without restarting the stack and that IntelliJ remote debug hits a breakpoint in `HealthResource`
- [x] 4.5 Create `scripts/smoke.ps1` and `scripts/smoke.sh` (health 200 with all `UP`, WSDL reachable, `getExamResult` for a known reference); verify both pass against the running stack

## 5. Web console

- [x] 5.1 Create `frontend/` with Vite `react-ts`, `react-router-dom`, Tailwind CSS v4, shadcn/ui, Vitest + Testing Library and the dev proxy `/sst-hub-backend → localhost:8080`; verify `npm run dev`, `npm run build` and `npm test` succeed
- [x] 5.2 Map the visual-guideline tokens to the shadcn theme variables and build `AppShell` (shadcn `Sidebar`, top bar), `PageHeader` (with `Breadcrumb`) and `SectionPanel`; verify visually on desktop and below 768px (sidebar collapsed and keyboard-operable)
- [x] 5.3 Create the typed client `src/api/health.ts`, `StatusBadge` (text plus color) and the "System status" page (loading, all UP, dependency DOWN with summary, backend unreachable with "Retry"); verify with Vitest tests for each state and manually against the backend
- [x] 5.4 Create `frontend/Dockerfile` (Node build stage, nginx serving static files and proxying `/sst-hub-backend/` to `wildfly:8080`) and add the `frontend` service on port 3000 to `docker-compose.yml`; verify `docker compose up --build` serves the console at `http://localhost:3000` with the status page showing everything `UP`

## 6. Documentation and end-to-end verification

- [x] 6.1 Write `docs/setup/local-environment.md` explaining each step (prerequisites, JDK 8 for local builds, Maven Wrapper, Dockerfile stages, `configure.cli` line by line, driver module vs deployment, datasource/JNDI, development mode, remote debug, port troubleshooting); verify by following it from a clean clone (after review, the detailed guide was kept as a maintainer-only document outside the repository; the README carries quick start, development mode and troubleshooting)
- [x] 6.2 Update the README with an overview, the one-command quick start, development mode and links to `docs/setup/` and the ADRs; verify the quick start as written
- [x] 6.3 Remove `docs/bootstrap/initial-foundation/` and update its references in the README, Blueprint (§13, §14), ADR-006 and `docs/sdd/openspec-workflow.md`; verify `grep -r "bootstrap/initial-foundation"` returns nothing outside history and archived changes
- [x] 6.4 End-to-end verification from a clean state (`docker compose down -v`, fresh clone): `docker compose up --build` brings the status page to all `UP`; `./mvnw clean verify`, `npm test`, both smoke scripts and `openspec validate --strict` succeed

## Workflow follow-up

- Review the full diff with the project owner, then merge `feature/project-foundation` into `develop` (`--no-ff`).
- Archive the change with `/openspec-archive-change` after acceptance.
- Cut `release/0.1.0` from `develop`, merge into `main` and tag `v0.1.0`.
