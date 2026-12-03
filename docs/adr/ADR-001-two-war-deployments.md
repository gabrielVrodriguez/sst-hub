# ADR-001 — Two independently deployable WAR artifacts

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

The product needs a main business application and a separate mock external clinic that exposes a SOAP contract. Keeping the provider inside the backend WAR would hide the integration boundary the project intends to demonstrate.

## Decision

Build two independent WAR artifacts:

1. `sst-hub-backend.war`: REST API, business workflow, persistence, SOAP client and Outbox processing.
2. `legacy-soap-provider.war`: standalone mock clinic SOAP provider exposing its own WSDL contract.

For the first release, both WARs may run in the same WildFly 26.1.3.Final instance, with independent deployment contexts and lifecycles. The provider must not be packaged inside the backend WAR.

## Consequences

- The build and deployment process must produce and deploy both WARs independently.
- Integration tests must verify communication across the deployed SOAP boundary.
- The topology demonstrates separate application deployments, not a microservices architecture. The backend remains a modular monolith.
- Separate WildFly instances or containers may be considered later, but are not required for the first release.

## Alternatives considered

- A SOAP provider embedded in the backend WAR: rejected because it obscures the external-system boundary.
- Two separately managed WildFly servers: deferred because it adds infrastructure overhead without improving the initial learning objective.
