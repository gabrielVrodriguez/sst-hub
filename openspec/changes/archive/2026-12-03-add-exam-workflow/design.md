# Design

## Context

M1 established the patterns this change reuses:
- domain entities with invariants;
- application services with `@Transactional`, plus repository ports with JPA adapters and mappers;
- Flyway migrations validated by Hibernate at deployment;
- the shared REST error and pagination conventions;
- MySQL integration tests (Testcontainers);
- shadcn-based list and form screens verified at 375px and 1366px.

Exams are the first aggregate with a lifecycle, so this change adds a state machine, a history and concurrency control. See proposal.md for scope and the specs for behavior.

## Goals / Non-Goals

**Goals:**
- Keep the state machine in the domain, so M3 (results) and M4 (ASO) can only build on valid states.
- Guarantee the business uniqueness rules in the database, not only in the service.
- Make concurrent changes fail loudly instead of silently overwriting each other.

**Non-Goals:**
- Result recording and completion (M3), and a generic workflow engine.
- Event sourcing: the history is an audit trail, not the source of state.

## Decisions

### D1 — Domain: `OccupationalExam` with intention-revealing transitions
- `OccupationalExam` (in `domain.exam`) exposes one method per business action:
  - `schedule(...)` (factory);
  - `markPerformed(now)`;
  - `reschedule(newDate, today, now)`;
  - `cancel(reason, now)`;
  - `assignClinicReference(reference)`.

  There is no setter for the status. Each method checks the current status and throws `InvalidStateTransitionException` (domain) when the action is not allowed. `complete(result)` is added in M3.
- `ExamType` covers the Brazilian occupational exam categories: `ADMISSION`, `PERIODIC`, `RETURN_TO_WORK`, `RISK_CHANGE` and `DISMISSAL`. `ExamStatus` holds `SCHEDULED`, `RESULT_PENDING`, `COMPLETED` and `CANCELLED`, with `isOpen()` for the first two.
- Every transition appends an `ExamStatusChange` (from, to, at, note) to a list of *pending* changes that the repository persists on save. The history is therefore produced by the same code that changes the state and cannot be forgotten by a caller.
- Time comes from the caller: `today` (date rules) and `now` (history timestamps), both derived from the injected business `Clock`. The domain stays deterministic and testable.
- *Alternative:* a generic transition table with `changeStatus(target)`. Rejected because it hides which business action happened and makes action-specific rules (reason, new date) awkward.

### D2 — Concurrency: client version plus JPA `@Version`
- The exam carries a `version`. Every action request sends the version the client loaded, and the service rejects a mismatch with `ConcurrentModificationException`. This catches stale screens, such as two users with the same exam open.
- The JPA entity has `@Version`, so a race between two transactions that read the same version is caught at flush (`OptimisticLockException`). The adapter translates it to the same exception.
- Both become HTTP 409 `CONCURRENT_MODIFICATION`, and the console reloads the exam and explains what happened.
- *Alternative:* pessimistic locking (`SELECT ... FOR UPDATE`). Rejected because conflicts are rare and locks hurt throughput; optimistic locking is the usual choice for user-driven edits.

### D3 — Uniqueness guaranteed by MySQL
- **One open exam per type and employee.** A *stored generated column* holds `open_exam_key = CASE WHEN status IN ('SCHEDULED','RESULT_PENDING') THEN CONCAT(employee_id, ':', exam_type) END`, with a unique index (`uk_exam_open_per_type`). MySQL has no partial indexes, but unique indexes accept many NULLs, so closed exams never conflict. The service pre-checks for a precise message, and the constraint covers concurrent requests. The constraint name maps to a conflict on `examType`.
- **Clinic reference.** Unique when present (`uk_exam_clinic_reference`), mapped to `clinicReference`.
- **CHECK constraints** restrict `status` and `exam_type` to the known values, a last line of defense against invalid data written outside the application.

### D4 — Persistence
- Migration `V3__create_occupational_exam.sql` creates:
  - `occupational_exam`: FK to `employee`, `version`, `cancellation_reason`, the generated column, and indexes on `(employee_id, scheduled_date)` and `(status, scheduled_date)`;
  - `exam_status_history`: FK to the exam, `changed_at TIMESTAMP(3)`, `note`.
- `ExamEntity` uses `@Version` and `@Enumerated(STRING)`. The generated column is not mapped (MySQL computes it, and Hibernate's validation ignores unmapped columns). The adapter appends the domain's pending history entries as `ExamStatusHistoryEntity` rows in the same transaction.
- Lists use a JOIN projection with the employee and company names (no N+1), ordered by scheduled date descending, then id.

### D5 — Application and REST: task-based endpoints
- `ExamService` (`@ApplicationScoped`, `@Transactional`): schedule, get (exam with employee, company and history), search, and one method per transition taking the expected version.
- REST actions are explicit commands rather than a generic status `PATCH`:
  - `POST /api/exams/{id}/performed`;
  - `POST /api/exams/{id}/reschedule`;
  - `POST /api/exams/{id}/cancel`;
  - `PUT /api/exams/{id}/clinic-reference`.

  Each takes `version` and returns the updated exam with its history. This mirrors the domain methods and leaves room for M3's `/request-result` and M4's `/aso` from the Blueprint.
- New mappers: `InvalidStateTransitionException` → 409 `INVALID_STATE_TRANSITION`, and `ConcurrentModificationException` → 409 `CONCURRENT_MODIFICATION`.
- Enum values travel as their codes (`PERIODIC`, `RESULT_PENDING`); the console owns the pt-BR labels.

### D6 — Frontend
- Navigation gets a new "Exames" entry. Routes: `/exames` (filters `status`, `tipo` and `funcionario` in the URL), `/exames/novo?funcionario=`, `/exames/:id`.
- `ExamStatusBadge` shows text plus icon per status: scheduled (calendar), awaiting result (clock), completed (check), cancelled (x).
- An `EmployeeCombobox` (server search) is used by the scheduling form, following the M1 company combobox.
- The detail page shows actions according to the status:
  - "Registrar realização" (a confirm dialog);
  - "Reagendar" (a dialog with a date field);
  - "Cancelar" (a dialog with a required reason);
  - an inline editor for the clinic reference.

  All of them send the loaded `version`. On `CONCURRENT_MODIFICATION` the page refetches and shows a toast. A vertical timeline renders the history.
- The employee detail page gets an "Exames" section (filtered list plus "Agendar exame").

### D7 — Tests
- **Domain:** every allowed and forbidden transition, the history entries, the date rules and the reason length.
- **Service (Mockito):** unknown employee, open-exam conflict, version mismatch and transitions delegated to the domain.
- **Integration (`*IT`):**
  - the open-exam unique constraint, including reuse after cancellation and different types;
  - clinic reference uniqueness;
  - history persistence and order;
  - `@Version` raising a concurrent modification when two entity managers update the same exam;
  - search filters.
- **REST:** the new mappers and DTO mapping.
- **Frontend:** the status badge, actions per status, the cancel dialog requiring a reason, and the scheduling form.
- **Smoke:** schedule an exam, register it as performed and check its status; accept an existing open exam on reruns.

## Risks / Trade-offs

- [Generated columns and Hibernate validation] An unmapped column is ignored by `validate`, and inserts must not write it. → Not mapped; the IT covers inserts.
- [Clients without the version] Actions require it. → Request validation reports `version` as required; the console always sends it.
- [The history grows unbounded] → Acceptable at prototype scale; the table is indexed by exam.
- [Time zones] Business dates use `America/Sao_Paulo` (M1 clock), and history timestamps are stored as UTC instants and formatted by the console.

## Migration Plan

Additive: V3 creates two new tables. Rollback in development is `docker compose down -v`.
