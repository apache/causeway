# webcomponents-build-baseline Specification

## Purpose

Establish a reproducible build and browser baseline for the webcomponents viewer before extracting its history while keeping the default core build independent.

## Requirements

### Requirement: Clean viewer reactor verification

The framework SHALL support validation and clean verification of the selected webcomponents reactor without previously installed viewer artifacts or changes to default core selection.

#### Scenario: Validate before packaging

- **WHEN** a contributor selects the viewer and runs validation from a clean checkout with an isolated Maven repository before packaging
- **THEN** Vue Petclinic validation succeeds without a previously installed shared-domain JAR
- **AND** missing required frontend assets still cause a diagnostic failure

#### Scenario: Verify the complete viewer

- **WHEN** the contributor runs the clean verification lifecycle with the viewer selected
- **THEN** all viewer libraries and embedded sample modules pass their applicable checks
- **AND** the HTMX Petclinic integration test compiles and executes its GraphQL assertions
- **AND** the build verifies the packaged frontend assets and runs the existing Node tests

#### Scenario: Build core independently

- **WHEN** a contributor builds without the viewer profile or marker
- **THEN** Maven preserves the existing core selection without viewer-specific prerequisites

### Requirement: Reproducible evidence before extraction

Maintainers SHALL establish a passing baseline in the existing repository before history extraction and retain evidence that supports comparable standalone and integrated runs.

#### Scenario: Record the passing baseline

- **WHEN** the complete build and the HTMX and Vue browser acceptance suites pass
- **THEN** the record identifies the source SHA, tools, commands, selected modules, test results, skips and asset checks
- **AND** a second clean checkout can reproduce the checks without private machine configuration

#### Scenario: Baseline incomplete or stale

- **WHEN** a required check fails, is omitted or loses coverage, or the intended extraction revision differs from the tested revision
- **THEN** extraction remains blocked until passing evidence covers the exact source revision and required suites
