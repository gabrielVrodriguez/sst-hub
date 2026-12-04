# Spec Delta

## ADDED Requirements

### Requirement: Simulated references
Besides the fixed catalog, the provider SHALL answer references of the form `SIM-<id>-<OUTCOME>` deterministically, so every integration outcome can be exercised on demand: `FIT` and `UNFIT` return a completed result with that conclusion, `PENDING` returns a pending result, `SLOW` answers only after 5 seconds, and `INVALID` returns a completed result without professional conclusion. Any other reference outside the catalog SHALL keep answering with the reference-not-found fault.

#### Scenario: Simulated fit result
- **WHEN** a client asks for `SIM-0007-FIT`
- **THEN** the provider returns status `COMPLETED`, conclusion `FIT` and a synthetic professional identifier

#### Scenario: Simulated pending result
- **WHEN** a client asks for `SIM-0007-PENDING`
- **THEN** the provider returns status `PENDING` without conclusion

#### Scenario: Simulated slow answer
- **WHEN** a client asks for `SIM-0007-SLOW`
- **THEN** the provider answers only after 5 seconds

#### Scenario: Simulated invalid answer
- **WHEN** a client asks for `SIM-0007-INVALID`
- **THEN** the provider returns status `COMPLETED` without professional conclusion

#### Scenario: Unknown simulated outcome
- **WHEN** a client asks for `SIM-0007-MAYBE`
- **THEN** the provider answers with the reference-not-found fault
