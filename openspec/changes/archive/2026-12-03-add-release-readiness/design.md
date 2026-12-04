# Design

## Context

- The stack runs with `docker compose up --build`, which applies migrations and deploys both WARs.
- Smoke scripts verify a running stack. There is no data until a user creates it, and there is no CI.
- The README is still the minimal M0 version.

## Goals / Non-Goals

**Goals:**
- From a clean clone: `docker compose up --build`, then one seed command, gives a populated system ready for the demo.
- Every push and pull request runs the same checks the project runs locally.
- A reviewer understands architecture, flows and decisions from the README alone.

**Non-Goals:**
- Deployment pipelines, image publishing, and release tagging automation.

## Decisions

### D1 — Seed through the API, not SQL
- `scripts/seed.sh` (POSIX `sh` plus `curl`) calls the REST API:
  - it registers 3 companies (one with an alphanumeric CNPJ) and 8 employees;
  - it schedules exams in every state (`SCHEDULED`; `RESULT_PENDING` with a pending clinic reference; `COMPLETED` `FIT` and `UNFIT` through the SOAP clinic; `CANCELLED`);
  - it issues ASOs for completed exams, whose events the dispatcher then delivers.
- **Why the API:** the data goes through the same validation, state machine, SOAP integration and outbox as real usage. SQL inserts could create states the application can never reach, and they would duplicate the schema knowledge.
- **Idempotency:**
  - fixed synthetic documents (409 means "already there", and the record is found by search);
  - fixed simulated clinic references `SIM-SEED<n>-<OUTCOME>`;
  - each exam step is skipped when the exam is already past it.
  - A rerun therefore creates nothing new and exits successfully.
- The seed puts the simulated target in `NORMAL`, so its events are delivered.
- It runs as a Compose service under the `seed` profile, with a pinned `curlimages/curl` image and the script mounted read-only, targeting `http://wildfly:8080`. It also runs from the host with Git Bash or a POSIX shell (`scripts/seed.sh [base-url]`). One implementation serves both, with no PowerShell twin, because the Compose route works on every OS with Docker.

### D2 — Overview page from existing endpoints
- The home page calls the existing list endpoints with `size=1` (reading `totalItems`) for companies, employees, ASOs and exams per status, plus `GET /api/outbox/summary`, in parallel, refreshing every 10 s.
- Each counter links to its filtered list (for example, exams awaiting a result).
- **Why no new `/api/overview` endpoint:** the counts already exist behind tested endpoints. A dedicated endpoint would add a cross-module query for a convenience screen. If the overview grew, a read-model endpoint would be the next step.

### D3 — CI (GitHub Actions)
- The workflow `ci.yml` runs on pushes and pull requests to `main` and `develop`, and on feature branches. It has three jobs:
  - **backend:** Temurin 8 via `actions/setup-java` with the Maven cache, then `./mvnw -B clean verify`. Testcontainers uses the runner's Docker, so the MySQL ITs run as they do locally.
  - **frontend:** Node from `frontend/.nvmrc` if present (otherwise the Dockerfile's major version), then `npm ci`, `npm run lint`, `npm test` and `npm run build`.
  - **specs:** `npx @fission-ai/openspec@<pinned> validate --all --strict`.
- Actions are pinned to major versions from the official publishers.

### D4 — Documentation
- **README:**
  - purpose and boundary;
  - a demo video slot, left as an explicit placeholder for the owner's recording;
  - quick start with seed;
  - architecture: a deployment diagram (Compose services and WARs), the hexagonal layers, the exam state machine, and sequences for the clinic result and for ASO plus outbox dispatch, all in Mermaid;
  - a decisions table linking the ADRs;
  - an API overview, testing strategy with counts, operations (dev mode, migrations, smoke, seed, troubleshooting), roadmap and repository layout.
- **`docs/demo.md`:** a timed demo script (about 7 minutes) with what to click and what to observe, including the failure modes (slow clinic, unavailable target, lost acknowledgement).
- The Mermaid diagrams are verified by rendering them with Mermaid in headless Chrome.

## Risks / Trade-offs

- [CI cannot run before a push] → The workflow uses only commands verified locally; its first run happens when the owner pushes.
- [The seed depends on the running stack and the simulated clinic] → The same dependencies as the demo itself; the seed waits for health and fails clearly.
- [Several overview requests] → Small, parallel and cached; acceptable for a home page.

## Migration Plan

No schema change.
