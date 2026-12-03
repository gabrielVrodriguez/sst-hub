# ADR-002 — Pragmatic Hexagonal Architecture

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

The core occupational workflow must remain testable independently from REST, SOAP, JPA and WildFly. The project also needs to remain understandable and small enough for a focused first release.

## Decision

Use a modular monolith organized with pragmatic Hexagonal Architecture (Ports and Adapters). The domain and application layers define business behavior and ports. REST, JPA, SOAP and event-delivery implementations live in adapters at the system boundary.

Dependency direction points inward:

- Domain does not depend on frameworks or infrastructure.
- Application use cases depend on domain types and ports.
- Inbound adapters translate external requests into use-case calls.
- Outbound adapters implement ports for persistence, SOAP and event delivery.

## Consequences

- Domain and use-case tests can run without WildFly.
- SOAP DTOs and JPA entities must not leak into domain models.
- Interfaces are introduced where they define a meaningful boundary, not mechanically for every class.
- The first implementation should include one end-to-end use case to validate the structure before multiplying packages and abstractions.

## Alternatives considered

- Layered architecture with framework dependencies throughout: rejected because it weakens isolation of business rules.
- Full microservices: rejected because the first release is one cohesive business workflow.
