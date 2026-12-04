# Spec Delta

## ADDED Requirements

### Requirement: Employee exams section
The employee detail page SHALL list the employee's exams (type, scheduled date, status) with links to their details and an action to schedule a new exam for that employee.

#### Scenario: Schedule from the employee page
- **WHEN** a user opens an employee and chooses to schedule an exam
- **THEN** the scheduling form opens with that employee preselected

#### Scenario: Employee without exams
- **WHEN** a user opens an employee without exams
- **THEN** the exams section states that there are no exams and offers the scheduling action
