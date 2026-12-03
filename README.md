# SST Hub

SST Hub is an independent occupational-health workflow application.

The first release explores a focused workflow involving company and employee records, occupational exams, a mock SOAP clinic integration, ASO issuance and transactional event processing.

## Documentation

- [Product and Technical Blueprint](PROJECT_BLUEPRINT.md)
- [Engineering instructions for Claude Code](CLAUDE.md)
- [Visual guidelines and design system](docs/design-system/visual-guidelines.md)
- [Architecture Decision Records](docs/adr/)
- [OpenSpec SDD workflow](docs/sdd/openspec-workflow.md)
- [OpenSpec project configuration example](docs/sdd/config.yaml.example)
- [OpenSpec changes and capability specs](openspec/)

## Technology baseline

- Java 8
- Java EE 8 (`javax.*`)
- WildFly 26.1.3.Final (standard EE 8 distribution; Java 8 compatibility; legacy-only target)
- Maven
- JAX-RS / JAX-WS / CDI / JPA / JTA
- MySQL
- React + TypeScript

The project is built on JDK 8 and runs on WildFly 26.1.3.Final over Java 8. The complete stack starts with Docker Compose (see ADR-007).

## Important boundary

This is an educational prototype using synthetic data. It is not a medical system, does not provide medical assessments and does not implement official eSocial transmission.

## Status

The product and architecture baseline is documented. Initialize OpenSpec at the repository root, then create the first change for the Java 8 / WildFly foundation. Use `docs/bootstrap/initial-foundation/` as reference material for that proposal. Prove the local toolchain and both deployable WARs before implementing business features.
