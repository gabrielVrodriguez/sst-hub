# Proposal

## Why

Occupational exams are the core of the occupational-health workflow: every clinic result (M3) and every ASO (M4) belongs to an exam. With companies and employees in place (M1), operations users now need to schedule exams for employees, follow them through a controlled lifecycle and see every status change. Without an explicit state machine, an exam could be completed twice, cancelled after completion or issued an ASO from the wrong state (Blueprint §6 UC-03, §7.2; roadmap milestone M2).

## What Changes

- Exam scheduling for an existing employee, with an exam type, a scheduled date and an optional clinic reference (the clinic's protocol number, used by the SOAP integration in M3).
- Exam types follow the Brazilian occupational-health categories: admission, periodic, return to work, risk change and dismissal.
- An exam lifecycle enforced by the domain:
  - `SCHEDULED` → `RESULT_PENDING` (exam performed, awaiting the clinic result);
  - `SCHEDULED` → `SCHEDULED` (reschedule);
  - `SCHEDULED` or `RESULT_PENDING` → `CANCELLED` (with a mandatory reason);
  - `COMPLETED` is reachable only by recording a result (M3);
  - `COMPLETED` and `CANCELLED` are terminal.

  Invalid transitions are rejected with a dedicated error.
- A status history for every exam (from, to, when, note) for traceability.
- At most one open exam (scheduled or awaiting result) of the same type per employee.
- Optimistic concurrency control on exams, so two concurrent status changes cannot silently overwrite each other.
- REST API under `/api/exams`: schedule, list/filter, detail with history, and action endpoints for the transitions.
- Web console: an exams list with status and type filters, a scheduling form, an exam detail page with status-dependent actions and a history timeline, and the exams section on the employee detail page. Statuses are shown with text and icons, never color alone.

### Assumptions to confirm in review

- New exams cannot be scheduled for a past date. Rescheduling follows the same rule.
- Registering that an exam was performed is a manual action in this milestone. M3 adds fetching the result from the clinic.
- The clinic reference is optional, unique across exams when present, and can be set while the exam is still `SCHEDULED`.
- Exams are not deleted. Cancellation keeps the record and its history.

## Capabilities

### New Capabilities
- `exam-lifecycle`: exam scheduling, the status state machine, cancellation and rescheduling, uniqueness of open exams per type, status history and concurrent-change protection, through the API and the web console.

### Modified Capabilities
- `api-conventions`: adds the error codes for invalid state transitions and concurrent modifications.
- `employee-registry`: the employee detail page lists the employee's exams and links to scheduling.

## Non-goals

- Fetching results from the clinic, recording results and completing exams (M3).
- ASO issuance (M4), notifications, clinic agendas and appointment times.
- Exam deletion and bulk scheduling.

## Impact

- Backend: domain (`OccupationalExam`, `ExamStatus`, `ExamType`, `ExamStatusChange`), application service and port, JPA adapter with `@Version`, REST resource and DTOs.
- Database: migration V3 with the `occupational_exam` table (a generated column enforcing one open exam per type) and the `exam_status_history` table.
- Tests: domain state machine, service, persistence integration (including the open-exam constraint and optimistic locking) and REST mapping; extended smoke tests.
- Frontend: exam screens, an exam status badge, a confirm dialog with reason, a history timeline and the employee exams section.
