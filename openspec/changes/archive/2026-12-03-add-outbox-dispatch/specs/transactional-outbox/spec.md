# Spec Delta

## MODIFIED Requirements

### Requirement: Event status visible with the ASO
The ASO detail SHALL report the status, attempt count, next attempt time, last error and processing time of its integration event, as they change through dispatching.

#### Scenario: Event awaiting dispatch
- **WHEN** a user retrieves a newly issued ASO before it is dispatched
- **THEN** its event is reported with status `PENDING`

#### Scenario: Event dispatched
- **WHEN** a user retrieves an ASO whose event was delivered
- **THEN** its event is reported with status `PROCESSED`, its attempt count and processing time
