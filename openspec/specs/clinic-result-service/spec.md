# clinic-result-service Specification

## Purpose

Defines the SOAP contract of the mock clinic provider, which represents an external legacy system that returns synthetic occupational exam results.

## Requirements

### Requirement: WSDL contract publication
The provider SHALL publish an original WSDL contract, versioned in the repository and reachable over HTTP at the service endpoint.

#### Scenario: WSDL request
- **WHEN** a client issues `GET` on the service endpoint with the `?wsdl` parameter
- **THEN** the provider returns the WSDL document describing the `ping` and `getExamResult` operations

### Requirement: Availability check
The provider SHALL offer a `ping` operation, without business parameters, that confirms the service is operational and reports the server time.

#### Scenario: Successful ping
- **WHEN** a client invokes `ping`
- **THEN** the provider responds with status `OK` and the current server time

### Requirement: Completed result lookup
`getExamResult` SHALL accept a clinic reference and, for a known reference with a completed result, SHALL return the external reference, status `COMPLETED`, the synthetic professional conclusion (`FIT` or `UNFIT`), the result timestamp and a synthetic professional identifier.

#### Scenario: Fit result
- **WHEN** `getExamResult` is invoked with a synthetic catalog reference whose result is fit
- **THEN** the response has status `COMPLETED` and conclusion `FIT`

#### Scenario: Unfit result
- **WHEN** `getExamResult` is invoked with a synthetic catalog reference whose result is unfit
- **THEN** the response has status `COMPLETED` and conclusion `UNFIT`

### Requirement: Pending result lookup
For a known reference whose result is not yet available, `getExamResult` SHALL return status `PENDING` with no professional conclusion.

#### Scenario: Pending reference
- **WHEN** `getExamResult` is invoked with a synthetic catalog reference marked as pending
- **THEN** the response has status `PENDING` and no professional conclusion

### Requirement: Unknown reference
For a reference absent from the catalog, `getExamResult` SHALL respond with a SOAP Fault declared in the contract that identifies the reference as not found.

#### Scenario: Nonexistent reference
- **WHEN** `getExamResult` is invoked with a reference that is not in the catalog
- **THEN** the provider responds with the reference-not-found SOAP Fault

### Requirement: Synthetic data only
The provider SHALL use synthetic data exclusively and SHALL NOT reproduce contracts, payloads or identifiers of real systems.

#### Scenario: Catalog inspection
- **WHEN** the provider's result catalog is inspected
- **THEN** every reference, professional identifier and conclusion is a fictitious value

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
