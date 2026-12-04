# Tasks

Branch: `feature/release-readiness` (from `feature/outbox-dispatch`, which it depends on). Commit at least once per task group, following Conventional Commits.

## 1. Seed data

- [x] 1.1 Write `scripts/seed.sh` (API-driven, idempotent) and the `seed` Compose service under a profile; verify on an empty database (every exam status, ASOs, processed events) and that a second run changes nothing

## 2. Web console

- [x] 2.1 Turn the home page into the operational overview (counts with badges and links, periodic refresh); verify with Vitest tests and through the console at 1366px and 375px on seeded data

## 3. Continuous integration

- [x] 3.1 Add `.github/workflows/ci.yml` (backend verify on JDK 8 with ITs, frontend lint/test/build, OpenSpec validation); verify the YAML parses and every job command passes locally from a clean clone

## 4. Documentation

- [x] 4.1 Write the final README (purpose, demo video slot, quick start with seed, Mermaid architecture, deployment, state machine and sequence diagrams, decisions, API, testing, operations) and `docs/demo.md`; verify links and render every Mermaid diagram
- [x] 4.2 Update `CLAUDE.md` (seed, CI, layout); verify the documented commands

## 5. Release verification

- [ ] 5.1 Reproduce the demo from a clean clone twice (images rebuilt, empty database, seed, demo script, both smoke scripts), plus `./mvnw clean verify`, `npm test` and `openspec validate --strict`

## Workflow follow-up

- Owner review: record the demo video and link it in the README, archive the changes in order, merge the features into `develop` in order, release and push (CI runs on the first push).
