# ADR-006 — OpenSpec as the official SDD workflow

- **Status:** Accepted
- **Date:** 2026-12-02

## Context

SST Hub is being developed with Claude Code and a specification-first process. The project needs a consistent, reviewable lifecycle for proposals, behavioral requirements, technical designs, implementation tasks and completed change history. The workflow must remain independent of the Java runtime and build toolchain.

## Decision

Adopt OpenSpec 2.x with its built-in `spec-driven` schema as the single official SDD workflow.

- OpenSpec manages proposals, capability specifications, design artifacts, tasks and archive/synchronization.
- Claude Code executes the OpenSpec skills and remains subject to `CLAUDE.md` and human review.
- Java 8 / Java EE 8 remain application compatibility constraints; OpenSpec does not alter them.
- Maven remains responsible for dependency management, compilation and builds.
- Install OpenSpec with project scope using `openspec init --scope project --tools claude`, so workflow skills are versioned with the repository.
- Store active changes in `openspec/changes/`, accepted capability specifications in `openspec/specs/`, and completed changes in `openspec/changes/archive/`.
- Keep the Blueprint and ADRs as product-wide and durable architecture documentation, respectively.

The earlier `specs/001-project-foundation/` draft is retained under `docs/bootstrap/initial-foundation/` as reference material for the first OpenSpec change. It is not a parallel specification source of truth.

## Consequences

- Every implementation change must have reviewed OpenSpec artifacts appropriate to its scope.
- The repository will include OpenSpec project skills under `.agents/skills/` and Claude Code integration under `.claude/skills/`.
- The generated skill files should be committed so the workflow is reproducible in another checkout.
- `openspec/config.yaml` carries concise SST Hub context and artifact/operation rules; the example is maintained at `docs/sdd/config.yaml.example`.
- Feature implementation remains subject to Java 8 compatibility checks, tests, code review and explicit human approval.
- The team must keep OpenSpec CLI and its generated skills reasonably current using `openspec update`.

## Alternatives considered

- Manually maintained `spec.md`, `plan.md` and `tasks.md` folders: rejected because they duplicate workflow responsibilities and do not provide the same integrated change lifecycle.
- Claude Code prompts without a specification tool: rejected because they weaken traceability and repeatability.
- A language-specific Java SDD framework: rejected because the SDD process should remain independent from the implementation language and runtime.
