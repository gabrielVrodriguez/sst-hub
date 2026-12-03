# ADR-007 — Containerized one-command runtime

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

SST Hub depends on a specific legacy-compatible toolchain: JDK 8, WildFly 26.1.3.Final, a MySQL driver registered in the server and a configured datasource. Reproducing this manually requires installing several tools, configuring `JAVA_HOME` correctly and running server administration commands, and it differs across operating systems. Anyone evaluating or contributing to the project must be able to run it without that setup.

## Decision

Run the complete stack with Docker Compose. `docker compose up --build` starts:

1. **mysql** — MySQL 8.0 with a healthcheck.
2. **wildfly** — a project-owned image: a Maven build stage on JDK 8 compiles both WARs, and a runtime stage on `eclipse-temurin:8` installs a checksum-verified WildFly 26.1.3.Final, applies a versioned `jboss-cli` script in embedded mode (MySQL driver module and datasource) and deploys both WARs.
3. **frontend** — the web console built with Node and served by nginx, which proxies API calls to WildFly.

A development override (`compose.dev.yaml`) mounts a local deployments directory for automatic redeploys and opens a JDWP remote-debug port. Datasource credentials are resolved from environment variables, with synthetic local defaults.

## Consequences

- Docker is the only prerequisite to run the project, and JDK 8 at runtime is guaranteed by the image.
- Server configuration is code: the same CLI script documents and reproduces every server change.
- Local builds still require JDK 8 for development; the Maven build enforces it.
- The first image build downloads Maven dependencies and WildFly and takes several minutes; layer and cache mounts mitigate later builds.
- WildFly 26.1 is unmaintained; the image is for local use only and must not be exposed publicly.

## Alternatives considered

- Manually installed WildFly configured by local scripts: rejected as the primary path because it is not portable and requires per-machine JDK and server setup. The CLI script remains usable against a local server.
- A community WildFly image: rejected because no maintained official image pairs WildFly 26.1.3.Final with JDK 8, and building the image documents every step.
- Packaging the backend as an executable jar: rejected because it would abandon the Java EE application-server model the project deliberately targets.
