# Spec Delta

## ADDED Requirements

### Requirement: Operational overview
The home page SHALL show current counts of companies, employees, exams by status, ASOs and integration events by status, each linking to the corresponding filtered list, refreshing periodically. Status counts SHALL use their badges (text and icon).

#### Scenario: Overview after seeding
- **WHEN** a user opens the home page of a seeded system
- **THEN** the page shows non-zero counts for companies, employees, completed exams, ASOs and processed events, and selecting "Aguardando resultado" opens the exam list filtered by that status
