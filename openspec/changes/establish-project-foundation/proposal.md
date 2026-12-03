# Proposal

## Why

Before implementing business rules, the project must prove its riskiest technical assumptions (Blueprint §18): Java 8 compilation against Java EE 8 (`javax.*`), deployment of two independent WARs to WildFly 26.1.3.Final, a MySQL datasource, SOAP communication between backend and provider, and a frontend connected to the API. This change delivers a *walking skeleton*: the smallest end-to-end slice that crosses every layer and every integration boundary, with no business rules (Blueprint §17, milestone M0; ADR-001, ADR-002, ADR-004).

## What Changes

- Maven monorepo layout with two independently deployable artifacts, `sst-hub-backend.war` and `legacy-soap-provider.war`, built on JDK 8.
- One-command runtime: `docker compose up --build` starts MySQL, WildFly 26.1.3.Final on Java 8 (configured with the driver, the datasource and both deployments) and the web console. Docker is the only prerequisite to run the project.
- Developer loop: automatic redeploy of locally built WARs and a remote-debug port, without rebuilding images.
- SOAP provider with an original, synthetic WSDL-first contract: an availability operation and an exam-result lookup over a fixed synthetic catalog.
- Backend REST health endpoint reporting database and SOAP provider availability. It is the first use case that validates the hexagonal organization (ports and adapters).
- React + TypeScript web console (shadcn/ui on Tailwind CSS, themed with project tokens) with the application shell and a system status page.
- Step-by-step environment documentation in `docs/setup/`, a README quick start and ADR-007 for the containerized runtime.
- Removal of `docs/bootstrap/initial-foundation/`, superseded by this change.

## Capabilities

### New Capabilities
- `deployment-platform`: deployable artifacts, Java 8 / Java EE 8 / WildFly 26.1.3 compatibility, independent deployments and the one-command runtime.
- `system-health`: REST availability check of the backend and its dependencies (database and SOAP provider).
- `clinic-result-service`: SOAP contract of the mock clinic provider (WSDL publication, availability check and synthetic result lookup).
- `web-console`: web application shell and system status page.

### Modified Capabilities
- None (first change of the project).

## Non-goals

- Companies, employees, exams, ASO and Outbox (milestones M1–M5).
- Full SOAP timeout and fault handling in the business flow (M3).
- CI, authentication, Redis and AWS.

## Impact

- New modules: `backend/`, `legacy-soap-provider/`, `frontend/`, root aggregator `pom.xml`.
- New runtime: `docker-compose.yml`, `compose.dev.yaml`, Dockerfiles and WildFly CLI scripts under `docker/`.
- Dependencies: Java EE 8 API (`provided`), MySQL Connector/J (WildFly module), JUnit 5, Mockito 4.x, JAX-WS Maven plugin (wsimport), React, Vite, TypeScript, Tailwind CSS, shadcn/ui, Vitest.
- Documentation: README, `docs/setup/`, ADR-007, references to the former `docs/bootstrap/`.
