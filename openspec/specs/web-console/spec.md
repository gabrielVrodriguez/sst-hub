# web-console Specification

## Purpose

Defines the SST Hub operational web interface: the navigation shell shared by every screen and the status page that shows system health.

## Requirements

### Requirement: Application shell
The web interface SHALL present a persistent shell with side navigation, a top bar with the product identity and a content area with a page header (title and breadcrumb).

#### Scenario: Opening the application
- **WHEN** the user opens the web application
- **THEN** the side navigation, the top bar and the home page with its header are displayed

#### Scenario: Narrow viewport
- **WHEN** the application is opened with a viewport narrower than 768px
- **THEN** the side navigation is collapsed and can be opened through a keyboard-operable control

### Requirement: System status page
The interface SHALL provide a status page that queries backend health and displays the overall status and each dependency's status with semantic indicators that do not rely on color alone.

#### Scenario: System available
- **WHEN** the user opens the status page and the backend reports every dependency `UP`
- **THEN** the page shows the overall status and each dependency as available

#### Scenario: Dependency unavailable
- **WHEN** the backend reports a dependency `DOWN`
- **THEN** the page shows the dependency as unavailable, with its error summary

#### Scenario: Backend unreachable
- **WHEN** the backend does not respond
- **THEN** the page shows a clear error message and a retry action

### Requirement: Own visual identity
The interface SHALL follow `docs/design-system/visual-guidelines.md` and SHALL NOT reproduce logos, proprietary icons, copy or screen compositions of third-party products.

#### Scenario: Visual review
- **WHEN** the screens are reviewed
- **THEN** colors, typography and components use the project tokens, with no third-party branding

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

### Requirement: Operational overview
The home page SHALL show current counts of companies, employees, exams by status, ASOs and integration events by status, each linking to the corresponding filtered list, refreshing periodically. Status counts SHALL use their badges (text and icon).

#### Scenario: Overview after seeding
- **WHEN** a user opens the home page of a seeded system
- **THEN** the page shows non-zero counts for companies, employees, completed exams, ASOs and processed events, and selecting "Aguardando resultado" opens the exam list filtered by that status
