# Tracing fixture execution

## Purpose

Limit JVM startup costs in tracing compatibility tests while preserving real instrumentation, scenario isolation and diagnostic evidence.

## Requirements

### Requirement: Bounded compatibility suite

The standard suite SHALL run all existing scenarios with at most eight fixture JVMs, retaining individual JUnit selection, real instrumentation, assertions and fresh Spring contexts.

#### Scenario: Standard run

- **WHEN** the full suite succeeds without optional capture
- **THEN** the original 56 scenarios execute in at most eight fixture processes across boot, agent, inactive and none

#### Scenario: Focused run

- **WHEN** a developer selects one JUnit method
- **THEN** only its scenarios run and the suite closes its workers

### Requirement: Scenario isolation

The harness SHALL keep telemetry separate across scenarios, preserve duplicate and absence checks and retain process exit semantics for offline captures.

#### Scenario: Successive scenarios

- **WHEN** the agent exports telemetry asynchronously
- **THEN** the harness waits for the scenario boundary and excludes harness markers and other scenarios from assertions

#### Scenario: Offline capture

- **WHEN** the developer enables the duration capture directory
- **THEN** the capture is written after its fixture process exits

### Requirement: Bounded waits and diagnostics

The harness SHALL identify each scenario and mode, report elapsed time, bound waits and terminate failed workers.

#### Scenario: Worker stalls

- **WHEN** a worker misses a deadline
- **THEN** the failure identifies the stage and scenario, provides fixture diagnostics and prevents reuse of the stalled worker
