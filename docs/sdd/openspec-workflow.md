# OpenSpec SDD workflow — SST Hub

## Purpose and boundaries

OpenSpec is the official, language-agnostic SDD tool for SST Hub. It organizes proposals, capability requirements, technical designs, task checklists and completed change history. It does not compile Java, manage Maven dependencies, run WildFly or replace tests.

- OpenSpec: requirements and change lifecycle.
- Claude Code: AI agent that executes the OpenSpec skills.
- Java 8 / Java EE 8: application runtime/API baseline.
- Maven: dependency management, compilation and build.
- IntelliJ IDEA: IDE for code navigation, debugging and review.

## Install on Windows

Use the official standalone installer in PowerShell (no Node.js runtime is required for the standalone CLI):

```powershell
irm https://openspec.dev/cli/install.ps1 | iex
openspec --version
```

Official installation instructions: https://openspec.dev/docs/installation

## Initialize at the repository root

```powershell
openspec init --scope project --tools claude
```

Project scope keeps the OpenSpec skills with the repository so the workflow is reproducible in another checkout. The current CLI creates `openspec/config.yaml`, `openspec/specs/`, `openspec/changes/` and Claude Code integration files under `.agents/skills/` and `.claude/skills/`. On Windows, the integration may use copies rather than symlinks. Commit the generated project skills; do not add `.agents/` or `.claude/skills/` to `.gitignore`.

Official setup guide: https://openspec.dev/docs/setup

## Configure the project context

After `init`, merge `docs/sdd/config.yaml.example` into the generated `openspec/config.yaml`. Preserve the CLI-generated `schema` and `skillsScope` values. Review the final YAML and validate it through OpenSpec commands.

The `spec-driven` schema produces the standard artifacts:

1. `proposal.md` — why the change is needed and what it changes.
2. `specs/<capability>/spec.md` — observable behavior and scenarios.
3. `design.md` — technical approach and trade-offs when needed.
4. `tasks.md` — ordered, checkable implementation work.

Official schema reference: https://openspec.dev/docs/schemas/spec-driven
Configuration reference: https://openspec.dev/docs/configuration/config-yaml

## First change to create

Use the existing foundation checklist only as source material:

`docs/bootstrap/initial-foundation/`

In Claude Code, start with:

```text
/openspec-propose Establish the Java 8 and WildFly project foundation
```

The first change should prove the local toolchain, Maven Java 8 compilation, the main backend WAR, the separate mock SOAP provider WAR, WSDL availability/consumption and deployment on the selected WildFly version. Keep business features out of this foundation change.

Use `/openspec-explore` before proposing only if a genuine technical uncertainty needs investigation. Review and approve all generated artifacts before invoking `/openspec-apply-change`.

## Daily workflow

```text
/openspec-explore <question>             # optional investigation
/openspec-propose <change description>   # proposal, specs, design, tasks
/openspec-apply-change                   # implement approved tasks
/openspec-archive-change                 # archive after verification and acceptance
```

Useful CLI commands:

```powershell
openspec list                 # active changes
openspec list --specs         # current capability specs
openspec status               # artifact/task progress
openspec show <change-name>   # inspect a change
openspec validate --strict    # validate structure and scenarios
openspec archive <change-name> # CLI alternative to the archive skill
```

Use the skill names actually installed by the CLI. OpenSpec 2.x uses skills such as `/openspec-propose`, not legacy 1.x command spellings.

## Rules for the SST Hub workflow

- Do not start implementation before the proposal, specs, design (when needed) and tasks are approved.
- Do not use a parallel root-level `specs/` folder. `openspec/specs/` is the accepted capability-spec store.
- Keep product-wide architecture in the Blueprint and durable decisions in ADRs; do not duplicate the entire Blueprint into every proposal.
- Keep feature requirements in OpenSpec and avoid implementation-specific detail in behavioral specs.
- Each task must include a verification step. Mark it complete only after actually running that verification.
- Keep changes small enough for focused branches, Conventional Commits and reviewable PRs.
- Claude may prepare changes and report suggested commits, but must not push, merge, create remote PRs or commit without explicit approval.
- Archive only after the owner accepts the implementation and tests/builds pass.

## Reference material

- OpenSpec CLI: https://openspec.dev/docs/cli
- Setup: https://openspec.dev/docs/setup
- Installation: https://openspec.dev/docs/installation
- `spec-driven` schema: https://openspec.dev/docs/schemas/spec-driven
- Project configuration: https://openspec.dev/docs/configuration/config-yaml
