# SPEC-001 — Project foundation and deployment proof

- **Status:** Ready for planning
- **Priority:** P0
- **Related ADRs:** ADR-001, ADR-004

## Objective

Establish a reproducible local development environment and prove that the project can build and deploy both independent Java 8 / Java EE 8 WAR artifacts to the selected WildFly 26.1.x server. This foundation must be proven before implementing business features.

## Scope

- Verify installed JDKs and configure Java 8 for Maven compilation and application execution.
- Configure IntelliJ IDEA with JDK 8 as the project SDK. The project language level remains Java 8.
- Verify Maven and dependency compatibility with Java 8.
- Start WildFly 26.1.x using Java 8.
- Establish the root project structure and independent Maven builds for `backend` and `legacy-soap-provider`.
- Build `sst-hub-backend.war` with one minimal REST health endpoint.
- Build `legacy-soap-provider.war` with one minimal SOAP operation and a published WSDL.
- Deploy both WARs independently to the same WildFly instance.
- Invoke the SOAP provider from a minimal backend-side client or integration smoke test.
- Document exact commands and environment requirements.

## Out of scope

- Company, employee, exam and ASO business features.
- MySQL schema and production-like persistence configuration beyond what is required for the deployment proof.
- Outbox dispatcher implementation.
- React screens and final design-system components.
- AWS services, Redis, authentication and real eSocial integration.

## Constraints

- Application source and bytecode target Java 8.
- Use Java EE 8 `javax.*` APIs; do not introduce `jakarta.*` package imports.
- WildFly 26.1.3.Final standard EE 8 distribution is the selected Java 8 compatibility target. This legacy server line is for an isolated educational demo only, not public production deployment.
- Two WARs remain independent deployment artifacts.
- No credentials or local machine paths may be committed.

## User stories

1. As a developer, I can build the backend WAR using the documented command so that the build is repeatable.
2. As a developer, I can build the SOAP provider WAR independently.
3. As a developer, I can deploy both WARs to the same WildFly instance without packaging one inside the other.
4. As a developer, I can call the backend health endpoint and confirm that the application is running.
5. As a developer, I can verify that the backend can call the SOAP provider using the published WSDL contract.
6. As a maintainer, I can follow the README to reproduce the foundation on a clean machine.

## Acceptance criteria

- [ ] `java -version`, `javac -version` and `mvn -version` are documented and show the intended toolchain.
- [ ] Maven compiles application code with Java 8 source/target compatibility.
- [ ] WildFly starts successfully with the selected Java 8 runtime.
- [ ] `sst-hub-backend.war` builds independently.
- [ ] `legacy-soap-provider.war` builds independently.
- [ ] Both WARs deploy successfully to the same WildFly instance.
- [ ] The REST health endpoint returns the documented success response.
- [ ] The SOAP WSDL is reachable and the sample operation returns the expected synthetic response.
- [ ] The backend-side SOAP client successfully invokes the provider in a smoke test.
- [ ] No `.private/`, credentials, generated artifacts or local machine configuration are tracked by Git.
- [ ] Setup and troubleshooting steps are documented.

## Open questions to resolve during the foundation spike

- Exact JDK 8 distribution and patch level.
- Maven Wrapper version and Java 8-compatible plugin versions.
- Whether the backend and provider share a root Maven reactor or are built as separate Maven projects.
- Exact JAX-WS client generation approach and WSDL placement.
