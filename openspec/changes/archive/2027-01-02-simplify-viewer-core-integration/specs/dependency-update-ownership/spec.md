## MODIFIED Requirements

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
