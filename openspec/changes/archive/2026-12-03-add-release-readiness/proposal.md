# Proposal

## Why

All business milestones (M0–M5) are implemented. The project must now be easy to evaluate and to trust:
- anyone should get a populated, working system with one or two commands;
- every change should be built and tested automatically;
- the documentation should explain the architecture and the decisions, with a demo anyone can reproduce (Blueprint §17 "Release readiness: README, diagrams, CI, seed data and reproducible demo"; roadmap milestone M6).

## What Changes

- **Synthetic seed data.** A seed script creates companies, employees and exams in every state through the public API, so the data passes every domain rule: clinic results over SOAP, ASOs and delivered outbox events.
  - It is idempotent, so a rerun reuses what exists.
  - It runs from the host or as a one-shot Compose service (`docker compose --profile seed run --rm seed`).
- **Operational overview.** The console's home page shows live counts (companies, employees, exams by status, ASOs, integration events by status) linking to the filtered lists.
- **Continuous integration.** A GitHub Actions workflow runs the backend build with unit and MySQL integration tests on JDK 8, the frontend lint, tests and build, and `openspec validate --strict`.
- **Release documentation:**
  - a final README (purpose, quick start, demo video slot, architecture and deployment diagrams, key flows, decisions, API overview, testing, operations);
  - `docs/demo.md`, a step-by-step demo script verified from a clean clone.

## Capabilities

### New Capabilities
- None.

### Modified Capabilities
- `deployment-platform`: synthetic seed data and continuous integration.
- `web-console`: operational overview on the home page.

## Non-goals

- Publishing images or deploying anywhere, release automation, the optional SQS adapter (M7), authentication.
- Recording the demo video (the README reserves its place).

## Impact

- Scripts: `scripts/seed.sh`, plus a `seed` service under a Compose profile.
- Frontend: home page overview.
- CI: `.github/workflows/ci.yml`.
- Docs: README, `docs/demo.md`, CLAUDE.md.
