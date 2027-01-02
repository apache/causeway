# dependency-update-ownership Specification

## Purpose

Keep dependency updates with the repository that owns each declaration and let Causeway maintainers choose when to integrate a verified child revision.

## Requirements

### Requirement: Independent update queues

Causeway SHALL retain Maven and GitHub Actions updates for core and leave viewer-owned declarations to the viewer repository.

#### Scenario: Viewer-only update

- **WHEN** Dependabot proposes a change to a viewer-only dependency
- **THEN** the recorded PR targets the viewer repository and no corresponding core update edits the viewer checkout or gitlink
- **AND** successful core Maven and Actions job evidence identifies the covered branch and manifests

#### Scenario: Shared version managed by core

- **WHEN** a dependency version is declared in a core BOM and inherited by the viewer
- **THEN** the declaration remains under core review and the viewer tests the resulting artifacts

### Requirement: Deliberate integration

Causeway SHALL advance a child pin only through an explicitly reviewed integration change.

#### Scenario: Child changes merge independently

- **WHEN** one or more dependency PRs merge upstream
- **THEN** the existing Causeway pin remains unchanged

#### Scenario: Viewer verifies core main

- **WHEN** standalone viewer CI runs
- **THEN** it verifies against a single checkout of Causeway main without maintaining a reverse pin or updating the Causeway gitlink

#### Scenario: Contributor refreshes submodule status

- **WHEN** the contributor requests fresh upstream tips
- **THEN** the launcher compares each pin with its configured submodule upstream without fetching core or reporting a core baseline

#### Scenario: Maintainer proposes a new viewer pin

- **WHEN** a maintainer selects a reachable viewer commit
- **THEN** the review identifies included updates and the combined Maven verification result for that exact pair of revisions

### Requirement: Repository onboarding and controls

Maintainers SHALL record version update coverage, security alerts and automated security PRs separately for core, viewer and each app as it joins.

#### Scenario: Hosted settings cannot be inspected

- **WHEN** repository permissions prevent verification
- **THEN** the record distinguishes unknown settings from disabled settings and names the confirmation required from administrators

#### Scenario: Application joins the workspace

- **WHEN** HelloWorld, SimpleApp, Petclinic or ReferenceApp joins
- **THEN** its checklist identifies applicable ecosystems, default and development branches, and repository-local CI that verifies the app as a standalone consumer
