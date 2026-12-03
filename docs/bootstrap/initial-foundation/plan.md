# Plan — SPEC-001 Project foundation

## Approach

Prove the riskiest compatibility and deployment assumptions before creating business modules. Keep the first implementation deliberately small.

## Work sequence

1. Inspect the local Java installations and select a Java 8 distribution.
2. Configure IntelliJ IDEA with JDK 8 as the project SDK and Java 8 language level.
3. Verify WildFly 26.1.3.Final startup on Java 8. Record the exact patch version and startup command.
4. Create the repository skeleton, `.gitignore`, root README and initial Maven structure.
5. Build and deploy a minimal backend WAR with one JAX-RS health endpoint.
6. Build and deploy the standalone SOAP provider WAR with a WSDL and one operation.
7. Add a minimal JAX-WS client invocation from the backend side and verify the response.
8. Document setup commands, deployment order and known compatibility constraints.

## Design constraints

- Do not implement domain features during this specification.
- Keep the two WAR artifacts independently buildable and deployable.
- Do not introduce Spring, Redis, AWS SDKs or unrelated dependencies.
- Prefer a reproducible CLI build; IntelliJ IDEA is used for navigation, debugging and review, not as the only build mechanism.

## Risks

- Java 8 dependency/plugin compatibility.
- JAX-WS tooling and WSDL generation differences across JDK distributions.
- WildFly deployment descriptors, context roots and endpoint publication.
- Local Java environment variables causing Maven or WildFly to use the wrong JDK.

## Verification

Run each build and deployment command from a clean terminal. Save the exact successful commands in the README. Do not mark the spec complete based only on IDE compilation.
