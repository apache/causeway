## MODIFIED Requirements

### Requirement: Reachable pinned viewer

Causeway SHALL register viewers/webcomponents as a direct submodule of https://github.com/apache/causeway-viewer-webcomponents.git only after the selected revision is publicly retrievable.

#### Scenario: Core contributor omits the checkout

- **WHEN** a fresh clone builds the default reactor or uses module-all without viewer selection
- **THEN** the build does not require or fetch viewer sources

#### Scenario: Contributor initialises the viewer

- **WHEN** a contributor initialises only viewers/webcomponents at the parent pin
- **THEN** the checked-out SHA equals the gitlink and remains independent of subsequent upstream branch movement
- **AND** the contributor guide identifies the viewer as pinned by core, HelloWorld and SimpleApp as pinned by the workspace, and Petclinic and ReferenceApp as planned
