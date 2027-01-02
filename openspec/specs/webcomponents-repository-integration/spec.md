# webcomponents-repository-integration Specification

## Purpose

Keep the Web Components viewer independently maintainable while allowing Causeway to build and document a verified revision alongside the framework.

## Requirements

### Requirement: Traceable extraction

The migration SHALL preserve relevant viewer history and authorship, publish a reproducible source-to-child revision mapping and leave Causeway history intact.

#### Scenario: Maintainer audits the import

- **WHEN** the maintainer compares the initial filtered tree with the recorded Causeway viewer subtree
- **THEN** paths, file contents and modes match before repository-specific adaptations
- **AND** representative Java, frontend and sample changes can be traced to their source revisions and authors, including identified earlier paths

### Requirement: Reachable pinned viewer

Causeway SHALL register viewers/webcomponents as a direct submodule of https://github.com/apache/causeway-viewer-webcomponents.git only after the selected revision is publicly retrievable.

#### Scenario: Core contributor omits the checkout

- **WHEN** a fresh clone builds the default reactor or uses module-all without viewer selection
- **THEN** the build does not require or fetch viewer sources

#### Scenario: Contributor initialises the viewer

- **WHEN** a contributor initialises only viewers/webcomponents at the parent pin
- **THEN** the checked-out SHA equals the gitlink and remains independent of subsequent upstream branch movement
- **AND** the contributor guide identifies the viewer as migrated and the four apps as planned

### Requirement: Independent and integrated builds

The viewer SHALL retain its Maven coordinates and support standalone verification against installed framework artifacts and combined verification through the optional root profile.
Application use of HTMX SHALL remain opt-in.

#### Scenario: Standalone viewer verification

- **WHEN** a maintainer builds the child outside the parent tree against a matching installed framework
- **THEN** its libraries and embedded samples build and pass the applicable tests without sibling application repositories
- **AND** frontend assets and GraphQL integration remain verifiable

#### Scenario: Combined verification

- **WHEN** a maintainer selects the pinned viewer using the profile, marker or both
- **THEN** the framework reactor includes each viewer project exactly once and verifies its non-skipped modules
- **AND** an application does not enable HTMX unless it imports the viewer module configuration

### Requirement: Distributed specification and documentation ownership

The migration SHALL give each live requirement a single authoritative home, preserve historical references and use the pinned revision for integrated viewer documentation.

#### Scenario: Maintainer follows a migrated requirement

- **WHEN** a maintainer consults the migration index for an existing viewer requirement or plan
- **THEN** the index identifies its current owner, destination and relevant archived evidence
- **AND** GraphQL provider contracts and framework build selection remain in Causeway

#### Scenario: Documentation is assembled

- **WHEN** the site and verification playbooks run with the pinned viewer present
- **THEN** both resolve viewer content and navigation at that revision
- **AND** a core-only checkout can still perform its documented core build without viewer content

#### Scenario: Integrated documentation checkout differs from the pin

- **WHEN** the local child HEAD differs from the recorded gitlink during integrated documentation verification
- **THEN** verification reports the mismatch before consuming the child documentation

### Requirement: Safe publication and verification

Maintainers SHALL verify the source baseline and imported history before publishing the viewer and SHALL preserve existing destination history.
Child CI SHALL verify the standalone build against an identified compatible framework revision.

#### Scenario: Source selection changes

- **WHEN** the selected source changes or intervening viewer edits are discovered before cutover
- **THEN** maintainers reconcile outstanding edits and repeat the baseline and tree comparison for the revised source before proceeding

#### Scenario: Destination changes during rehearsal

- **WHEN** a fresh remote check identifies unexpected destination refs
- **THEN** publication stops for reconciliation without overwriting those refs or replacing the parent directory

#### Scenario: Viewer build runs independently

- **WHEN** CI runs for a child revision
- **THEN** it records both source SHAs, installs matching core artifacts without the viewer and verifies the child independently of the parent checkout layout and external apps

### Requirement: Discoverable integrated viewer guides

The framework site SHALL expose the pinned Web Component Viewers guide from global navigation and relevant framework documentation whenever the component is included.

#### Scenario: Reader selects a viewer

- **WHEN** a reader opens Components → Viewers from the home page or a nested guide page
- **THEN** Web UI (HTMX) and Web UI (Vue) open their respective getting-started guides alongside Wicket, GraphQL and REST
- **AND** the overview leads to both HTMX and Vue getting-started guides

#### Scenario: Reader configures local authentication

- **WHEN** a reader opens Extensions → Security with or without viewer content
- **THEN** SecMan Spring Authentication opens the framework guide for local accounts

#### Scenario: Reader evaluates deployment choices

- **WHEN** a reader visits the documentation home, Components landing page, deployment options, Maven dependencies guide or M3 release notes
- **THEN** each page links to the viewer guidance
- **AND** the guidance explains rich GraphQL, host selection, activation and limitations compared with Wicket
- **AND** the M3 feature entry identifies CAUSEWAY-4056

#### Scenario: Site excludes the optional viewer

- **WHEN** the site is built without viewer content
- **THEN** no header, framework page or reference index links to absent viewer pages
- **AND** Wicket, GraphQL and REST remain reachable

### Requirement: Viewer reference coverage

The integrated reference guide SHALL provide navigable configuration and public Java API documentation for the pinned viewer.

#### Scenario: Developer configures a host

- **WHEN** a developer follows the configuration index
- **THEN** HTMX and SecMan settings include property names, defaults where applicable and purposes
- **AND** Vue frontend options are distinguishable from server settings

#### Scenario: Developer integrates the Java modules

- **WHEN** a developer browses the viewer API index
- **THEN** the public bootstrap and extension types are documented with their owning artifacts and integration points
- **AND** the entries remain reachable after reference regeneration
