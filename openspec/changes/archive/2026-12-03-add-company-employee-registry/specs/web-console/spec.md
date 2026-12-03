# Spec Delta

## ADDED Requirements

### Requirement: Mobile usability
Every screen SHALL be fully usable at viewport widths from 375px to desktop widths, without horizontal page scrolling. Forms SHALL use a single column on narrow viewports, and data tables SHALL either scroll within their own container or switch to a compact card layout.

#### Scenario: Registry list on a phone
- **WHEN** a user opens the companies or employees list at 375px width
- **THEN** every record's key data and its link to details are reachable without horizontal page scrolling

#### Scenario: Form on a phone
- **WHEN** a user opens a registration form at 375px width
- **THEN** the fields are shown in a single column and the save action is reachable

### Requirement: Registry navigation
The side navigation SHALL include entries for the companies and employees registries, and the active entry SHALL reflect the current section, including its detail and form pages.

#### Scenario: Navigating to companies
- **WHEN** a user selects "Empresas" in the navigation
- **THEN** the companies list opens and the "Empresas" entry is marked as active

#### Scenario: Inside a detail page
- **WHEN** a user is on an employee's detail page
- **THEN** the "Funcionários" entry is marked as active
