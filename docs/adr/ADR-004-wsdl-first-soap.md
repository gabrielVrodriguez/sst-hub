# ADR-004 — WSDL-first SOAP integration

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

The first release must demonstrate a real SOAP integration boundary between the backend and an external-clinic simulation. A small, explicit contract makes the integration testable and avoids coupling the product to a third-party private interface.

## Decision

Use an original, synthetic WSDL-first contract for the mock clinic. The `legacy-soap-provider.war` exposes the SOAP endpoint. The backend consumes it through a JAX-WS client generated or configured from the WSDL.

The initial operation retrieves an exam result using a clinic reference and returns an external reference, result status, professional conclusion, result timestamp and synthetic professional identifier. The SOAP adapter maps transport DTOs and SOAP faults into application-level outcomes.

## Consequences

- The WSDL is versioned as a first-class integration contract.
- Provider and consumer must be tested independently and together.
- Timeouts, SOAP Faults, malformed responses and unavailable-provider scenarios must be handled explicitly.
- No real company WSDL, credentials, payloads or proprietary contract may be copied.

## Alternatives considered

- REST-only mock integration: rejected because it would not demonstrate the SOAP requirement.
- Code-first SOAP contract: not selected because WSDL-first makes the external contract explicit and independently reviewable.
