# Tasks

Branch: `feature/exam-workflow` (from `develop`). Commit at least once per task group, following Conventional Commits.

## 1. Schema

- [x] 1.1 Write `V3__create_occupational_exam.sql` (exam table with version, cancellation reason, CHECK constraints, the stored generated `open_exam_key` with `uk_exam_open_per_type`, `uk_exam_clinic_reference`, indexes; `exam_status_history` table); verify it applies on an empty MySQL 8.4 after V1–V2 and that inserting two open exams of the same type for one employee fails while a cancelled one does not block

## 2. Domain

- [x] 2.1 Implement `ExamType`, `ExamStatus`, `ExamStatusChange`, `InvalidStateTransitionException` and `OccupationalExam` (schedule, markPerformed, reschedule, cancel, assignClinicReference; pending history entries; version); verify with unit tests for every allowed and forbidden transition, date and reason rules, and the history produced

## 3. Application

- [x] 3.1 Define `ExamRepository` (save with history, findById, existsOpenExam, search with employee/company/status/type filters, history query), `ExamDetails`/`ExamSummary` read models, `ConcurrentModificationException` and `ExamService` (schedule, get, search, transitions with expected version, clinic reference); verify with Mockito tests for unknown employee, open-exam conflict, version mismatch and delegated transitions

## 4. Persistence

- [x] 4.1 Implement `ExamEntity` (`@Version`), `ExamStatusHistoryEntity` and `JpaExamRepository` (history append, JOIN projection search, constraint and optimistic-lock translation); verify the WAR deploys with schema validation
- [x] 4.2 Add `ExamRepositoryIT` (save and find with history order, open-exam constraint including reuse after cancellation and other types, clinic reference uniqueness, `@Version` conflict between two entity managers, search filters); verify `./mvnw verify` passes

## 5. REST API

- [x] 5.1 Add the 409 mappers (`INVALID_STATE_TRANSITION`, `CONCURRENT_MODIFICATION`), `ExamResource` (schedule, search, detail, performed, reschedule, cancel, clinic-reference) and DTOs with unit tests; verify on the running stack with a UTF-8 API script covering 201, 200, 400, 404 and both 409 codes
- [x] 5.2 Extend both smoke scripts to schedule an exam (accepting an existing open exam on reruns), register it as performed and check the status; verify both pass twice in a row

## 6. Web console

- [x] 6.1 Add the "Exames" navigation entry, `ExamStatusBadge`, exam type/status labels, the exams API client, `EmployeeCombobox` and a reusable confirm/reason dialog; verify with Vitest tests
- [x] 6.2 Implement the exams list (status/type/employee filters in the URL, pagination), the scheduling form and the exam detail (status-dependent actions, clinic reference editor, history timeline, concurrent-modification handling); verify with Vitest tests (actions per status, cancel requires reason, conflict handling)
- [ ] 6.3 Add the exams section to the employee detail page; verify the full flow manually and with the viewport check at 375px and 1366px (no horizontal overflow)

## 7. Integration and documentation

- [ ] 7.1 Update `CLAUDE.md` if commands, rules or layout changed, and the documentation touched by the change; verify the documented commands
- [ ] 7.2 End-to-end verification from a clean clone (images rebuilt): stack healthy, an exam scheduled, performed and cancelled through the console at 1366px and 375px, both smoke scripts, `./mvnw clean verify`, `npm test` and `openspec validate --strict`

## Workflow follow-up

- Owner review, merge into `develop`, archive and release `v0.3.0` after acceptance.
