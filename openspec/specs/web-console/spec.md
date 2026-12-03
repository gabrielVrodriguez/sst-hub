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
