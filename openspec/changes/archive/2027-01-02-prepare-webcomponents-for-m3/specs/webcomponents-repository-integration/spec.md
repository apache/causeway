## ADDED Requirements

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
