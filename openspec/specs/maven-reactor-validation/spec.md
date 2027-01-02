# Maven reactor validation

## Purpose

Detect Maven 4 project model errors before merge while preserving Maven 3 build coverage and the Wicket UI test dependency.

## Requirements

### Requirement: Wicket tester dependency ownership

The BOM SHALL manage `org.apache.wicket:wicket-tester` once at the Wicket version and the Wicket UI test module SHALL declare it once with test scope and inherit its version.

#### Scenario: Read the project model

- **WHEN** Maven 3 or Maven 4 reads the framework reactor
- **THEN** neither project produces a duplicate Wicket tester diagnostic and the UI tests retain access to Wicket tester

### Requirement: Maven compatibility on pull requests and main

The Java verification job SHALL validate pull requests targeting main with the same Maven 4 version used to build main and retain a full Maven 3 build for valid pull requests.

#### Scenario: Maven 4 rejects a project model

- **WHEN** a pull request introduces a duplicate dependency rejected by Maven 4
- **THEN** the Java check fails during reactor validation before the full build

#### Scenario: Pull request passes validation

- **WHEN** the reactor passes Maven 4 validation on a pull request targeting main
- **THEN** the Java job runs the full Maven 3 build regardless of the source branch name

#### Scenario: Push to main

- **WHEN** changes land on main
- **THEN** the Java job uses Maven 4 for the full build
