# webcomponents-distribution Specification

## Purpose

Manage the optional Web Component Viewers through the framework BOM and verify that applications can install both hosts from matching release artifacts.

## Requirements

### Requirement: Complete viewer dependency management

The Causeway BOM SHALL manage all five viewer libraries at the framework version without enabling a host or requiring a viewer checkout to build core.

#### Scenario: Application imports the BOM

- **WHEN** a consumer declares versionless dependencies in group `org.apache.causeway.viewer` with prefix `causeway-viewer-webcomponents-`
- **THEN** the suffixes `foundation`, `htmx`, `vue`, `htmx-security-secman` and `vue-security-secman` resolve at the BOM version
- **AND** both SecMan integrations resolve `org.apache.causeway.extensions:causeway-extensions-secman-authentication-spring` at the framework version without the retired viewer bridge
- **AND** the aggregator POM remains managed and sample applications are excluded

#### Scenario: Core build omits the viewer

- **WHEN** a contributor builds core without the optional checkout
- **THEN** BOM processing succeeds without fetching viewer sources or activating a viewer

### Requirement: Reproducible viewer distribution

Release verification SHALL demonstrate that both documented host installations work from matching candidate artifacts and identify how to obtain the Vue frontend package.

#### Scenario: Clean candidate consumption

- **WHEN** independent consumers follow the HTMX and Vue guides with empty caches against the candidate
- **THEN** all five viewer JARs and their POMs resolve without local reactor or snapshot dependencies
- **AND** both applications render a domain object through rich GraphQL and complete an action
- **AND** the verification record identifies the tested revisions, artifact versions and results

#### Scenario: Vue package installation

- **WHEN** a developer follows the documented Vue installation using the matching release sources
- **THEN** the developer can obtain and install a versioned `@apache-causeway/vue-viewer` package with its peers and build a frontend without a sibling checkout
- **AND** the guide identifies required server resources and only advertises verified registry versions

#### Scenario: Incomplete candidate

- **WHEN** only local rehearsal artifacts are available or an artifact is missing or mismatched
- **THEN** verification reports the gap and cannot claim candidate success
