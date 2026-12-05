# SST Hub --- Product & Technical Blueprint

> **Status:** Draft 0.4\
> **Date:** 2026-12-02\
> **Product name:** SST Hub (working name)\
> **Document type:** Product vision, scope and technical architecture

------------------------------------------------------------------------

## 1. Purpose of this document

This document establishes the product and engineering baseline for SST
Hub. It describes:

-   the problem the product intends to solve;
-   the target users and main workflows;
-   the functional scope of the first release;
-   the domain model and business rules;
-   the architectural style and technology choices;
-   the integration strategy for REST, SOAP and asynchronous events;
-   quality, testing, delivery and documentation practices;
-   the product interface direction and reusable design-system principles.

This document is the project's initial source of truth. Implementation
decisions must remain consistent with it. If a requirement or technical
decision changes, update the relevant specification or Architecture
Decision Record (ADR) before silently changing the implementation.

## 2. Product identity

### 2.1 Product summary

**SST Hub** is a small occupational health and safety management
application focused on the lifecycle of occupational exams and the
issuance of Occupational Health Certificates (ASO).

The application manages companies and employees, schedules occupational
exams, obtains exam results from an external clinic through a SOAP
integration, records the result, and issues an ASO when the required
information is available.

After an ASO is issued, the application records a domain integration
event in a transactional outbox. The first release processes this event
locally. The event publishing boundary is designed so that a message
broker such as AWS SQS can be introduced later without changing the core
business rules.

### 2.2 Product vision

Provide a clear, traceable and maintainable workflow for a common
occupational-health process, demonstrating how a business application
can coordinate internal records, a legacy SOAP integration and
asynchronous downstream processing.

### 2.3 Product principles

1.  **Business workflow first:** every technical component must support
    a concrete business requirement.
2.  **Traceability:** important state changes must be queryable and
    auditable.
3.  **Legacy interoperability:** SOAP is treated as a real integration
    boundary, not merely a technology demonstration.
4.  **Controlled modernization:** modern engineering practices are
    applied without pretending the legacy environment does not exist.
5.  **Small and understandable architecture:** prefer a modular monolith
    over distributed services without a demonstrated need.
6.  **Testable business rules:** domain behavior must be testable
    without starting the application server.
7.  **Privacy by design:** use synthetic data only; do not store real
    medical or personal information.
8.  **Operational clarity:** prioritize dense, structured workflows that
    help users enter, review and track business data efficiently.

## 3. Business context and rationale

Occupational health workflows connect several actors and records:

-   a company that employs workers;
-   employees whose occupational health records must be maintained;
-   occupational exams that are scheduled and performed;
-   clinics or external providers that return exam information;
-   an ASO generated from a completed exam and its recorded professional
    conclusion;
-   downstream systems that may receive occupational-health events.

When these steps are handled across disconnected systems or manual
processes, common risks include duplicated records, delayed updates,
inconsistent statuses, integration failures that are difficult to
investigate, and limited visibility into the history of a process.

SST Hub explores a bounded version of this problem. It is intentionally
not a complete occupational-health platform. Its purpose is to model one
end-to-end workflow with enough depth to demonstrate business modeling,
integration, persistence, testing and operational traceability.

### 3.1 Assumptions to validate

The following are product assumptions for this prototype, not claims
about a specific organization's internal processes:

-   company and employee records are prerequisites for scheduling an
    exam;
-   exam results may be supplied by an external clinic;
-   the external clinic may expose a SOAP service;
-   an ASO can only be issued after a valid exam result has been
    recorded;
-   issuing an ASO may trigger a downstream event;
-   external integrations can fail, time out or return invalid data.

## 4. Users and actors

  -----------------------------------------------------------------------
  Actor                               Responsibility
  ----------------------------------- -----------------------------------
  Operations user                     Maintains company and employee
                                      records and manages exam workflows

  External clinic system              Returns the result of an exam
                                      through the mock SOAP contract

  Integration dispatcher              Processes pending outbox events

  Downstream event consumer           Represents a future recipient of
                                      occupational-health events
  -----------------------------------------------------------------------

Authentication and fine-grained authorization are outside the first
release. The prototype must not be used with real employee or medical
records.

## 5. Scope

### 5.1 First-release objectives

The first release must demonstrate one coherent, executable workflow:

1.  Register a company.
2.  Register an employee linked to that company.
3.  Schedule an occupational exam for the employee.
4.  Request or retrieve the exam result from a mock external clinic
    through SOAP.
5.  Validate and persist the returned result.
6.  Issue an ASO only when the exam has a completed result and the
    required professional conclusion is present.
7.  Prevent issuing more than one ASO for the same exam.
8.  Persist a downstream integration event in the same transaction as
    the ASO issuance.
9.  Process the pending event through a local dispatcher and retain its
    processing status.
10. Display the main records and statuses through a small web interface.

### 5.2 In scope

-   Company registration and consultation.
-   Employee registration and consultation.
-   Occupational exam scheduling and status management.
-   Independently deployable mock external clinic SOAP provider WAR.
-   Main backend WAR with a WSDL-based SOAP client.
-   Two separate WAR deployments on the WildFly application server.

-   ASO issuance and consultation.
-   Transactional Outbox.
-   Local event dispatch and retry handling.
-   REST API.
-   Minimal React interface.
-   Automated unit tests for domain and application behavior.
-   Integration checks for persistence and SOAP communication.
-   Docker Compose for local infrastructure.
-   CI pipeline for build and tests.
-   Technical documentation and architecture diagrams.

### 5.3 Product interface direction

The interface will take inspiration from the visual language of
traditional occupational-health and enterprise-management software,
including a legacy enterprise reference screen reviewed during product
definition. The
reference is a guide to workflow density and information organization,
not a specification to reproduce pixel by pixel.

SST Hub must have its own visual identity. It must not reuse another
product's logo, proprietary icons, illustrations, text, or exact screen
composition. The target is a more contemporary interpretation of an
operational ERP/SaaS interface.

Design principles:

-   **Information density with hierarchy:** keep forms and tables
    efficient without making labels, controls or status hard to scan.
-   **Structured forms:** group related fields into clearly titled
    sections, with consistent labels, spacing and validation feedback.
-   **Data-first tables:** support filtering, sorting, pagination and
    clear row-level actions where the workflow needs them.
-   **Operational navigation:** use a persistent application shell with
    a left navigation area, a compact top bar, page title and contextual
    actions.
-   **Subtle visual treatment:** use restrained borders, surfaces,
    shadows and semantic status colors; avoid oversized decorative
    cards.
-   **Responsive behavior:** optimize for desktop workflows while
    preserving usable navigation and readable data on smaller screens.
-   **Accessibility:** maintain visible focus states, sufficient color
    contrast, clear form errors and keyboard-operable controls.

The frontend is desktop-first and fully usable on mobile devices from
375px wide; every screen is verified at mobile and desktop widths. The
layout may use a collapsible
sidebar, compact top navigation, page headers, section panels, form
controls, data tables, status indicators, alerts and confirmation
dialogs. Component details and design tokens are maintained in
`docs/design-system/visual-guidelines.md`.

The initial green/teal direction is a proposal inspired by that
reference, not an official color specification from any third-party
product. Exact color tokens, typography and spacing values remain
subject to visual review during frontend implementation.

### 5.4 Explicitly out of scope

-   Real medical assessment or diagnosis.
-   Real employee health records or personally identifiable data.
-   Legal certification or regulatory compliance.
-   Official eSocial authentication, signing or transmission.
-   A production-ready implementation of the eSocial S-2220 layout.
-   Full PCMSO management.
-   Medical scheduling, billing or clinic administration.
-   Authentication, authorization and multi-tenant security.
-   Production-grade PDF signing or document storage.
-   Real AWS infrastructure in the first release.
-   Redis caching in the first release.
-   Microservices, Kubernetes or distributed deployment.
-   Spring Boot or Struts implementation in the first release.

### 5.5 Important regulatory boundary

The prototype may use the S-2220 event as a business-context reference,
but any generated payload is **illustrative only**. It is not an
official eSocial payload and must never be transmitted to the real
eSocial environment.

ASO aptitude information must be supplied as synthetic data by the mock
clinic. SST Hub does not calculate medical fitness, recommend treatment
or replace the judgment of a qualified occupational-health professional.

## 6. Main use cases

### UC-01 --- Register a company

An operations user creates a company record with a legal name and a
synthetic registration identifier.

**Acceptance criteria**

-   A company must have a non-empty legal name.
-   The synthetic registration identifier must be unique within the
    prototype.
-   Invalid input returns a meaningful validation response.
-   The company can be retrieved after creation.

### UC-02 --- Register an employee

An operations user creates an employee record linked to an existing
company.

**Acceptance criteria**

-   The referenced company must exist.
-   Required employee fields must be validated.
-   An employee cannot be created with a missing company relationship.
-   Employee queries can be filtered by company.

### UC-03 --- Schedule an occupational exam

An operations user schedules an exam for an employee.

**Acceptance criteria**

-   The employee must exist.
-   The exam type and scheduled date must be present.
-   The initial status is `SCHEDULED`.
-   The exam receives a stable internal identifier.
-   Invalid state transitions are rejected.

### UC-04 --- Obtain an exam result through SOAP

The main application requests a result from the mock clinic SOAP
provider.

**Acceptance criteria**

-   The SOAP client communicates through a WSDL-defined contract.
-   The external reference is mapped to the internal exam.
-   Connection errors and timeouts are translated into application-level
    errors.
-   Invalid or unknown external responses do not silently complete the
    exam.
-   The interaction is logged without exposing unnecessary personal
    data.

### UC-05 --- Record an exam result

The application validates and records the result returned by the clinic.

**Acceptance criteria**

-   A result can only be associated with an existing exam.
-   A completed exam cannot be completed again with a conflicting
    result.
-   The professional conclusion is stored as received from the synthetic
    provider.
-   The exam transitions to `COMPLETED` only after successful validation
    and persistence.

### UC-06 --- Issue an ASO

An operations user requests issuance of an ASO for a completed exam.

**Acceptance criteria**

-   The exam must exist and be `COMPLETED`.
-   The required result and professional conclusion must exist.
-   Only one ASO can be issued for an exam.
-   The issuance and outbox event are persisted atomically.
-   The ASO can be retrieved with its exam and employee references.

### UC-07 --- Process an outbox event

A dispatcher finds pending events and passes them to a local event sink.

**Acceptance criteria**

-   The event is created in the same database transaction as ASO
    issuance.
-   A successfully processed event is marked as processed.
-   A failed attempt is retained with an attempt count and error
    summary.
-   Processing the same event more than once does not create duplicate
    business effects.
-   A future message broker can replace the local sink behind an
    application port.

## 7. Domain language and model

The initial domain contains the following concepts:

  -----------------------------------------------------------------------
  Concept                             Meaning
  ----------------------------------- -----------------------------------
  Company                             Organization associated with
                                      employees

  Employee                            Worker linked to a company

  OccupationalExam                    Exam requested for an employee

  ExamResult                          Synthetic result returned by the
                                      clinic

  ASO                                 Occupational Health Certificate
                                      associated with a completed exam

  ClinicReference                     Identifier used by the external
                                      clinic

  OutboxEvent                         Durable record of an event waiting
                                      to be dispatched
  -----------------------------------------------------------------------

### 7.1 Proposed relationships

-   One `Company` has many `Employee` records.
-   One `Employee` has many `OccupationalExam` records.
-   One `OccupationalExam` has zero or one accepted `ExamResult`.
-   One completed `OccupationalExam` may have zero or one `ASO`.
-   One ASO issuance creates one outbox event.

### 7.2 Initial status model

**Occupational exam**

-   `SCHEDULED`
-   `RESULT_PENDING`
-   `COMPLETED`
-   `CANCELLED`

**Outbox event**

-   `PENDING`
-   `PROCESSING`
-   `PROCESSED`
-   `FAILED`

Retries may return a failed event to `PENDING`, subject to a bounded
retry policy. A terminal failure must remain observable and must not be
silently discarded.

### 7.3 ASO aptitude

The mock clinic may return a synthetic professional conclusion such as
`FIT` or `UNFIT`. The application stores the supplied value; it does not
infer or calculate it.

## 8. Architecture

### 8.1 Architectural style

The backend will be a **modular monolith using pragmatic Hexagonal
Architecture (Ports and Adapters)**.

A modular monolith is appropriate because the first release has one
cohesive business workflow and does not justify the operational cost of
independently deployed microservices.

Hexagonal Architecture is used to keep business rules independent from
external mechanisms such as REST, SOAP, JPA and event delivery.

The architecture must remain pragmatic. Do not introduce interfaces,
factories or abstractions unless they isolate a meaningful boundary or
improve testability.

### 8.2 Logical layers

``` text
React Web Client
       |
       v
REST Adapter (JAX-RS)
       |
       v
Application Layer
  - Use cases
  - Input/output DTOs
  - Ports
       |
       v
Domain Layer
  - Entities
  - Value objects
  - Domain rules
       |
       +--------------------+
       |                    |
       v                    v
Persistence Adapter     SOAP Adapter
(JPA / MySQL)           (JAX-WS client)
       |
       v
Outbox Persistence
       |
       v
Local Event Dispatcher
       |
       v
Local Event Sink
(future SQS adapter)
```

### 8.3 Dependency rules

1.  Domain code must not depend on REST, SOAP, JPA, CDI or WildFly APIs.
2.  Application use cases may depend on domain types and ports.
3.  Infrastructure adapters implement ports defined inward.
4.  REST resources translate HTTP requests into application commands and
    results.
5.  SOAP DTOs must not leak into the domain model.
6.  Persistence models must be mapped to domain objects at the adapter
    boundary.
7.  Framework-specific code must remain at the edges.

### 8.4 Deployment topology

The solution will produce two independently deployable WAR artifacts:

1. `sst-hub-backend.war`: the main application, exposing REST endpoints
   and containing the business workflow, persistence, SOAP client and
   Outbox processing.
2. `legacy-soap-provider.war`: a standalone mock clinic application
   exposing the WSDL-defined SOAP service consumed by the backend.

For the first release, both WARs may be deployed to the same WildFly
26.1 instance while remaining separate applications with independent
contexts and deployment lifecycles. This demonstrates separate Java EE
application deployments without introducing multiple server instances
or unnecessary infrastructure. The SOAP provider must not be packaged
inside the backend WAR.

The backend remains a modular monolith. Two WAR deployments do not mean
the main business application is being split into microservices; the
second WAR exists to model an external legacy integration boundary.

### 8.5 Patterns used intentionally

  -----------------------------------------------------------------------
  Pattern / practice      Where it applies        Reason
  ----------------------- ----------------------- -----------------------
  Repository              Persistence ports       Isolates use cases from
                                                  JPA details

  Adapter                 SOAP client and REST    Translates external
                          boundary                contracts into
                                                  application contracts

  Dependency Inversion    Application ports       Keeps business
                                                  workflows independent
                                                  from infrastructure

  Transactional Outbox    ASO issuance            Prevents the database
                                                  update and event record
                                                  from diverging

  Idempotency             Event processing and    Makes retries safe
                          ASO issuance            

  Strategy                Only if multiple real   Avoids conditional
                          processing policies     logic when behavior
                          emerge                  genuinely varies
  -----------------------------------------------------------------------

Do not add Factory, Builder, Observer or Strategy merely to increase the
number of patterns in the codebase.

## 9. Technology decisions

  -----------------------------------------------------------------------
  Concern                 Selected technology     Reason
  ----------------------- ----------------------- -----------------------
  Language/runtime        Java 8                  Explicit compatibility
                                                  target for the
                                                  legacy-style
                                                  application

  Enterprise platform     Java EE 8 (`javax.*`)   Matches the Java 8-era
                                                  enterprise programming
                                                  model

  Application server      WildFly 26.1.3.Final    Reference server
                                                  compatible with Java SE
                                                  8 and Java EE 8

  Build                   Maven                   Standard build and
                                                  dependency management

  REST                    JAX-RS                  Java EE REST endpoint
                                                  implementation

  SOAP                    JAX-WS                  SOAP contract and
                                                  client integration

  Dependency injection    CDI                     Managed components and
                                                  dependency wiring

  Persistence             JPA                     Object-relational
                                                  persistence

  Transactions            JTA                     Transaction boundaries,
                                                  including ASO plus
                                                  Outbox

  Validation              Bean Validation         Input and
                                                  domain-boundary
                                                  validation

  Database                MySQL 8                 Relational persistence

  Schema migrations       Flyway (SQL)            Versioned schema applied
                                                  before deployment
                                                  (ADR-008)

  Backend tests           JUnit 5 + Mockito 4.x   Unit testing while
                                                  preserving Java 8
                                                  compatibility

  Frontend                React + TypeScript      Small operational
                                                  interface

  Frontend build          Vite                    Lightweight
                                                  development/build
                                                  tooling

  UI components           shadcn/ui + Tailwind    Accessible, owned
                          CSS                     components themed with
                                                  project tokens

  Runtime                 Docker Compose          One-command stack:
                                                  MySQL, WildFly on JDK 8
                                                  and web console
                                                  (ADR-007)

  CI                      GitHub Actions          Automated build and
                                                  test verification
  -----------------------------------------------------------------------

### 9.1 Compatibility constraints

-   Use `javax.*` APIs, not `jakarta.*` namespace imports.
-   Do not use Java language features introduced after Java 8.
-   Pin WildFly to `26.1.3.Final`, the final 26.1 patch release, to retain the Java SE 8 / EE 8 baseline. WildFly 27 and later move to Java SE 11+ and newer Jakarta EE APIs.
-   WildFly 26.1.x is a legacy, no-longer-maintained server line. Use it only for this isolated educational compatibility project; do not expose the local demo publicly or present it as a production security baseline.
-   Configure Maven compilation with Java 8 source/target compatibility.
-   Keep dependencies compatible with Java 8.
-   Mockito 5 requires Java 11; use Mockito 4.x for this Java 8
    baseline.
-   Pin plugin and dependency versions after validating the complete
    build.
-   The JDK used to run the IDE may be newer than the JDK used to
    compile and run the application.

### 9.2 IDE and local development environment

The selected IDE is **IntelliJ IDEA**. It runs on its own bundled
runtime, which is independent of the Java version used by the project.
The local machine should have:

-   Docker, which is the only requirement to run the complete stack;
-   JDK 8 as the IntelliJ project SDK and as the JDK used by the Maven
    Wrapper for local builds;
-   Node.js for frontend development.

The project is built on JDK 8 itself, not cross-compiled from a newer
JDK. The Maven build enforces this and fails with an explicit message
when another JDK is used. WildFly runs on JDK 8 inside its container
(ADR-007).

Claude Code is used from a terminal as the implementation agent.
IntelliJ IDEA is the environment for inspecting code, navigating types,
debugging the application and reviewing changes. The Maven CLI build
remains the source of truth; the project must not depend on IDE-only
configuration.

## 10. Integration design

### 10.1 SOAP: mock external clinic

A separate `legacy-soap-provider` application will expose a small SOAP
service representing an external clinic system.

The main backend will consume the provider through a WSDL-based JAX-WS
client.

Proposed operation:

``` text
getExamResult(clinicReference)
    -> exam result
       - external exam reference
       - result status
       - professional conclusion
       - result timestamp
       - synthetic professional identifier
```

The SOAP provider is a simulation. It must not imitate or use a real
organization's private contract.

The SOAP adapter is responsible for: - request/response mapping; -
timeout configuration; - transport and SOAP fault handling; - response
validation; - conversion to an application result type.

### 10.2 Transactional Outbox

When an ASO is issued, the application must persist the ASO and an
outbox event in one JTA transaction.

``` text
BEGIN TRANSACTION
  INSERT ASO
  INSERT OUTBOX_EVENT (status = PENDING)
COMMIT
```

A dispatcher later reads pending records and sends them to a local event
sink. The current implementation candidate is a container-managed EJB
Timer (`@Schedule`) running inside the backend deployment. This is a
proposal to validate during the foundation spike, not a finalized ADR.
The dispatcher must claim work safely, avoid concurrent duplicate
processing and keep retries bounded.

The outbox event should contain: - unique event ID; - event type; -
aggregate ID; - creation timestamp; - serialized synthetic payload; -
processing status; - attempt count; - last error summary; - processed
timestamp, when applicable.

A unique event ID and idempotent consumer behavior are required. The
design must assume that a message may be delivered or attempted more
than once.

### 10.3 eSocial boundary

The prototype may name its illustrative downstream event
`S2220_SIMULATED`, but it will not implement official eSocial
validation, signing, authentication or transmission.

### 10.4 Future AWS adapter

The application port for event publishing should make it possible to add
an AWS SQS adapter later. SNS fan-out and Lambda processing are possible
future extensions, not first-release requirements.

## 11. Frontend design system

The frontend will use a small, reusable design system rather than
implementing each screen independently. The initial component vocabulary
includes:

-   `AppShell`, `Sidebar` and `TopBar` for global navigation;
-   `Breadcrumbs` and `PageHeader` for page context and actions;
-   `SectionPanel` for grouped form and detail sections;
-   `FormField` and shared input components for consistent labels,
    validation and help text;
-   `DataTable`, filters and pagination for operational lists;
-   `StatusBadge`, `InlineAlert`, `Toast` and `EmptyState` for system
    feedback;
-   `ConfirmDialog` for consequential actions.

Avoid building a generic dashboard dominated by oversized KPI cards.
Summary indicators are useful when they support a decision, but the main
experience should prioritize the actual work: records, forms, tables,
status and traceability.

The design tokens and component behavior are specified in
`docs/design-system/visual-guidelines.md`. The guidelines are a living
product document and must be updated when the visual direction is
changed.

## 12. Proposed REST API

Initial endpoint proposal:

  ----------------------------------------------------------------------------------
  Method                  Endpoint                           Purpose
  ----------------------- ---------------------------------- -----------------------
  `POST`                  `/api/companies`                   Create a company

  `GET`                   `/api/companies`                   List companies

  `GET`                   `/api/companies/{id}`              Get a company

  `POST`                  `/api/employees`                   Create an employee

  `GET`                   `/api/employees`                   List/filter employees

  `GET`                   `/api/employees/{id}`              Get an employee

  `POST`                  `/api/exams`                       Schedule an exam

  `GET`                   `/api/exams`                       List/filter exams

  `GET`                   `/api/exams/{id}`                  Get exam details

  `POST`                  `/api/exams/{id}/request-result`   Request result from
                                                             SOAP provider

  `POST`                  `/api/exams/{id}/complete`         Record/confirm a result

  `POST`                  `/api/exams/{id}/aso`              Issue an ASO

  `GET`                   `/api/asos/{id}`                   Get an ASO

  `GET`                   `/api/outbox`                      Inspect event
                                                             processing status
  ----------------------------------------------------------------------------------

Endpoint names and payloads will be finalized in the relevant feature
specifications before implementation.

## 13. Repository structure

``` text
sst-hub/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/
│       │   │   └── com/ssthub/
│       │   │       ├── domain/
│       │   │       ├── application/
│       │   │       ├── adapters/
│       │   │       │   ├── inbound/rest/
│       │   │       │   └── outbound/
│       │   │       │       ├── persistence/
│       │   │       │       ├── soap/
│       │   │       │       └── events/
│       │   │       └── infrastructure/
│       │   ├── resources/
│       │   └── webapp/
│       └── test/
├── legacy-soap-provider/
│   ├── pom.xml
│   └── src/
├── frontend/
│   ├── package.json
│   └── src/
├── docker/                     # Dockerfiles, WildFly CLI scripts, nginx config
├── docker-compose.yml          # one-command runtime
├── compose.dev.yaml            # development overrides (redeploy, debug)
├── pom.xml                     # Maven aggregator/parent
├── PROJECT_BLUEPRINT.md
├── docs/
│   ├── adr/
│   │   ├── ADR-001-two-war-deployments.md
│   │   ├── ADR-002-hexagonal-architecture.md
│   │   ├── ADR-003-transactional-outbox.md
│   │   ├── ADR-004-wsdl-first-soap.md
│   │   ├── ADR-005-visual-direction.md
│   │   ├── ADR-006-openspec-sdd.md
│   │   ├── ADR-007-containerized-runtime.md
│   │   └── ADR-008-schema-migrations.md
│   ├── design-system/
│   │   └── visual-guidelines.md
│   ├── sdd/
│   │   ├── openspec-workflow.md
│   │   └── config.yaml.example
│   ├── architecture/
│   └── diagrams/
├── openspec/                   # created by `openspec init`
│   ├── config.yaml
│   ├── specs/                  # accepted/current capability specifications
│   └── changes/                # active proposals and implementation plans
│       └── archive/            # completed changes
├── .agents/skills/             # OpenSpec skills, tracked in this repository
├── .claude/skills/             # Claude Code skill integration, tracked
├── .gitignore
├── CLAUDE.md
└── README.md
```

The `.private/` directory is a local-only workspace and is deliberately
excluded from version control. It must not be included in generated
public documentation, commits or releases.

## 14. SDD --- Spec-Driven Development with OpenSpec

**OpenSpec is the official SDD workflow for SST Hub.** It is language-agnostic: it manages specifications, change proposals, design decisions and implementation tasks. It does not determine the Java runtime or replace Maven, the compiler, tests or the application server.

The project uses:

- **OpenSpec 2.x (`spec-driven` schema):** proposal, capability specs, design and tasks, plus archive/synchronization of completed changes.
- **Claude Code:** the AI implementation agent that operates the OpenSpec workflows.
- **Java 8 / Java EE 8:** the application's runtime and enterprise API baseline; independent from OpenSpec.
- **Maven:** Java dependency management, compilation and build verification.

### 14.1 Sources of truth

- `PROJECT_BLUEPRINT.md`: product scope and high-level technical baseline.
- `docs/adr/`: accepted architectural decisions and their consequences.
- `openspec/config.yaml`: concise project context and workflow rules supplied to OpenSpec.
- `openspec/specs/`: current accepted capability requirements (the behavioral source of truth).
- `openspec/changes/`: active proposals, delta specifications, technical designs and task plans.
- `openspec/changes/archive/`: completed change history.
- `CLAUDE.md`: permanent instructions for Claude Code, including Java 8 constraints, architecture boundaries, privacy and Git discipline.

Do not create a second active SDD system in a root-level `specs/` directory. An earlier foundation draft served only as input to the first OpenSpec change (`establish-project-foundation`) and was removed once that change superseded it.

### 14.2 Standard OpenSpec lifecycle

Use the built-in `spec-driven` schema and its standard artifacts:

1. **Explore (when useful):** investigate an uncertain problem or compare approaches before proposing a change.
2. **Propose:** create a change proposal describing why it is needed, what changes and which capabilities are affected.
3. **Specify:** define observable behavior, requirements and testable scenarios in capability delta specs.
4. **Design:** document implementation approach, impacted modules, contracts, data changes, risks and alternatives when the change requires it.
5. **Tasks:** break implementation into small, ordered, verifiable checkboxes.
6. **Apply:** implement only the approved tasks, one logical task at a time, updating task status as work is verified.
7. **Verify:** run the relevant tests/builds, inspect the diff and validate the change against the proposal/specs/tasks.
8. **Archive:** after acceptance, archive the completed change so its specification deltas are synchronized into `openspec/specs/`.

A feature must not enter implementation before its proposal, relevant specifications and task breakdown have been reviewed and approved by the project owner.

### 14.3 Initial setup (Windows + Claude Code)

Install the standalone OpenSpec CLI in PowerShell (it does not require Node.js to run):

```powershell
irm https://openspec.dev/cli/install.ps1 | iex
openspec --version
```

From the repository root, initialize OpenSpec with project-scoped Claude Code skills so the workflow files are versioned with the repository:

```powershell
openspec init --scope project --tools claude
```

The current OpenSpec CLI creates `openspec/config.yaml`, `openspec/specs/`, `openspec/changes/` and the Claude Code skill integration. With project scope, skills are placed under `.agents/skills/` and linked/copied into `.claude/skills/`; keep these generated workflow files under version control. Do not ignore these directories in `.gitignore`.

After initialization, review the generated `openspec/config.yaml` and merge the project guidance from `docs/sdd/config.yaml.example`. Do not replace the generated schema or skill files with hand-written alternatives.

Restart Claude Code if it was already open so it discovers the installed skills.

### 14.4 Changes per milestone

Each roadmap milestone (section 17) is one OpenSpec change. The first change,
`establish-project-foundation` (M0), established the Java 8 build, both WAR deployments, the
containerized runtime, the WSDL-first SOAP contract, the health check and the web console shell,
without business features. Later milestones start with:

```text
/openspec-propose <milestone scope>
```

Use `/openspec-explore` first only if there is a material unresolved design question. Use `/openspec-apply-change` only after the proposal, specs, design and tasks are approved. Once the change is complete and verified, use `/openspec-archive-change`.

Useful CLI checks:

```powershell
openspec list
openspec list --specs
openspec status
openspec validate --strict
```

### 14.5 Rules for AI-assisted implementation

- All repository content, including OpenSpec artifacts, ADRs and documentation, is written in English. Brazilian domain terms (ASO, eSocial, PCMSO) keep their original form. Exceptions: user-facing text (UI and the API messages it displays) and `README.md` are written in Brazilian Portuguese.
- Specifications describe observable behavior and acceptance criteria, not internal class names or implementation details.
- Design documents explain technical decisions and trade-offs; ADRs remain the record of durable architecture decisions.
- Tasks must be small, ordered by dependency and independently verifiable. Include tests and documentation in the task group that requires them.
- Do not invent ambiguous business rules. Stop and ask the project owner when a decision affects scope, behavior, security or architecture.
- Do not mark a task complete unless the stated verification was actually executed and passed.
- Do not silently change accepted specs or ADRs to make an implementation appear compliant; propose a new OpenSpec change or ADR update.
- OpenSpec is not a substitute for human review. The project owner must understand and approve the code before commit/PR.

See `docs/sdd/openspec-workflow.md` for the practical setup and workflow reference.

## 15. Git and code review workflow

### 15.1 Branching model (Gitflow)

-   `main`: released versions only. Every merge into `main` is tagged
    (`vMAJOR.MINOR.PATCH`).
-   `develop`: integration branch; the default target for completed
    work.
-   `feature/<short-description>`: new work, branched from `develop` and
    merged back with `--no-ff`. One roadmap milestone (one OpenSpec
    change) maps to one feature branch.
-   `release/<version>`: stabilization of a version, branched from
    `develop`, merged into both `main` and `develop`.
-   `hotfix/<version>`: urgent fixes branched from `main`, merged into
    both `main` and `develop`.

Each completed milestone produces a minor release (`v0.1.0` for M0,
`v0.2.0` for M1, and so on); `v1.0.0` marks release readiness (M6).

### 15.2 Conventional Commits

Commit in small, coherent phases (at least one commit per task group),
never as a single end-of-milestone commit. Use the
`type(scope): description` format with an imperative, lowercase
description:

``` text
feat(backend): add employee registration
fix(backend): reject exam completion without a result
test(backend): cover aso issuance rules
refactor(backend): isolate clinic response mapping
feat(frontend): add system status page
build(docker): add wildfly runtime image
docs(adr): record containerized runtime decision
chore(openspec): propose project foundation change
```

Types: `feat`, `fix`, `test`, `refactor`, `docs`, `build`, `ci`,
`chore`, `perf`, `style`. Scopes: `backend`, `provider`, `frontend`,
`docker`, `build`, `adr`, `openspec`, `docs`.

Commit messages must describe the change, not the tool or agent that
produced it.

### 15.3 Pull Requests

Each PR must include:

-   purpose and context;
-   summary of changes;
-   related specification/task;
-   tests executed and results;
-   API or schema changes;
-   known limitations;
-   reviewer checklist.

Keep PRs small and focused. A PR should be reviewable without
understanding unrelated changes.

### 15.4 Human approval

An AI coding agent may inspect, plan, edit and run tests. It must not
push branches, create remote PRs, merge changes or perform destructive
Git operations without explicit user approval.

## 16. Quality strategy

### Unit tests

Prioritize: - exam status transitions; - exam-result validation; - ASO
issuance eligibility; - duplicate ASO prevention; - event creation; -
idempotent event processing.

### Integration tests

Cover: - JPA persistence against the configured database; - REST
request/response behavior; - SOAP request/response mapping; -
transaction behavior for ASO plus Outbox.

### Manual verification

A documented happy-path scenario must be executable from a clean local
environment:

1.  start MySQL and WildFly;
2.  deploy the SOAP provider;
3.  deploy the backend;
4.  create a company and employee;
5.  schedule an exam;
6.  retrieve a result from SOAP;
7.  issue an ASO;
8.  inspect the outbox event and its processing status;
9.  open the frontend and inspect the resulting records.

### Definition of Done

A task is done only when: - acceptance criteria are met; - tests
relevant to the change pass; - no unrelated changes are included; -
error cases are handled; - documentation is updated where needed; - the
diff has been reviewed by the project owner.

## 17. Delivery roadmap

The plan prioritizes a coherent vertical slice over breadth. Each
milestone delivers backend behavior, automated tests and the frontend
screens that expose it, so the product is demonstrable at every step.
Each milestone is implemented through one OpenSpec change.

  -----------------------------------------------------------------------
  Milestone               Focus                   Done when
  ----------------------- ----------------------- -----------------------
  M0                      Foundation              Java 8 build, MySQL,
                                                  WildFly datasource,
                                                  both WARs deployed,
                                                  frontend shell running

  M1                      Company and employee    Records, persistence,
                                                  REST, tests and screens

  M2                      Exam workflow           Scheduling, status
                                                  transitions, tests and
                                                  screens

  M3                      SOAP integration        WSDL-first provider,
                                                  JAX-WS client, failure
                                                  handling and tests

  M4                      ASO and Outbox          Atomic ASO + Outbox
                                                  persistence, duplicate
                                                  prevention and screens

  M5                      Event dispatch          Dispatcher, bounded
                                                  retries, idempotency
                                                  and Outbox screen

  M6                      Release readiness       README, diagrams, CI,
                                                  seed data and
                                                  reproducible demo

  M7 (optional)           SQS adapter             Outbox delivery to a
                                                  local SQS emulator
                                                  behind the same port
  -----------------------------------------------------------------------

If scope must be reduced, cut optional milestones and secondary screens
first. Do not sacrifice the domain rules, SOAP integration, testability
or documentation to add more technologies.

The release package includes a clear README, an architecture/deployment
diagram and reproducible demo instructions.

## 18. Risks and mitigations

  -----------------------------------------------------------------------
  Risk                                Mitigation
  ----------------------------------- -----------------------------------
  Java EE / WildFly configuration     Prove a minimal WAR deployment
  consumes too much time              before building features

  Java 8 dependency incompatibility   Pin and verify dependency versions
                                      early

  SOAP integration complexity         Keep the WSDL contract small and
                                      isolate the client behind a port

  JPA and transaction configuration   Validate MySQL datasource and one
  delays                              persistence operation during
                                      foundation work

  Overengineering                     Require every abstraction to solve
                                      a documented problem

  AI-generated code is incorrect or   Require specifications, tests, diff
  inconsistent                        review and explicit acceptance

  Scope expands                       Keep the out-of-scope list visible
                                      and defer enhancements
  -----------------------------------------------------------------------

## 19. Future evolution

Possible extensions after the first release:

-   AWS SQS adapter for outbox delivery;
-   SNS fan-out and Lambda consumer;
-   Redis cache for read-heavy reference data;
-   authentication and role-based access;
-   audit trail and operational dashboards;
-   official eSocial integration after legal and technical requirements
    are separately specified;
-   migration study from Java EE to newer Jakarta EE versions;
-   comparative implementation of selected use cases with Spring.

These are roadmap candidates, not commitments for the first release.

## 20. Reference material

-   WildFly 26.1 Getting Started Guide:
    https://docs.wildfly.org/26.1/Getting_Started_Guide.html
-   WildFly 26.1 release announcement:
    https://www.wildfly.org/news/2022/04/14/WildFly261-Final-Released/
-   WildFly 26.1.3.Final release announcement:
    https://www.wildfly.org/news/2023/01/18/WildFly-26-1-3-is-released/
-   WildFly 26.1.3.Final downloads:
    https://www.wildfly.org/downloads/
-   WildFly 26.1 Developing Applications Guide:
    https://docs.wildfly.org/26.1/Getting_Started_Developing_Applications_Guide.html
-   IntelliJ IDEA Java language-level documentation:
    https://www.jetbrains.com/help/idea/project-settings-and-structure.html

------------------------------------------------------------------------

**Document status:** Draft 0.4. This revision selects IntelliJ IDEA, replaces the calendar-based plan with a milestone roadmap, and adopts the containerized runtime, Gitflow and English-only documentation. The Outbox pattern is accepted, but the local dispatcher mechanism remains subject to a technical spike.

### Revision history

-   **0.1:** initial product and technical baseline.
-   **0.2:** documented the two independently deployable WARs,
    desktop-first operational UI direction, reference-screen principles,
    initial design-system component vocabulary and EJB Timer as an
    Outbox dispatcher candidate. No third-party product branding or
    exact screen reproduction is intended.
-   **0.3:** added the initial ADR set and foundation SDD specification,
    corrected the README/document paths and Git ignore baseline, and
    updated Eclipse runtime guidance for the current 2026-09 release.
-   **0.4:** selected IntelliJ IDEA as the IDE, replaced the
    calendar-based delivery plan with a milestone roadmap (M0-M7),
    adopted English for all repository content, a JDK 8 build, a
    one-command Docker Compose runtime (ADR-007), shadcn/ui with
    Tailwind CSS, and Gitflow with Conventional Commits.
