## ADDED Requirements

### Requirement: Independent starter pins

The release workspace SHALL record reviewed, publicly retrievable JPA development commits as direct HTTPS submodules at `repos/causeway-app-helloworld` and `repos/causeway-app-simpleapp`.

#### Scenario: Initialise a single starter

- **WHEN** a contributor initialises either starter in a fresh non-recursive clone
- **THEN** its HEAD matches the corresponding workspace gitlink
- **AND** the other starter and viewer remain uninitialised

#### Scenario: Development branches advance

- **WHEN** either app publishes a newer commit on v4-SNAPSHOT
- **THEN** a checkout of the same workspace revision still selects its original pin

### Requirement: Separate consumer builds

The framework SHALL keep both apps outside its Maven reactor and support verification as standalone consumers of locally installed snapshots.

#### Scenario: Framework builds with or without apps

- **WHEN** the default, module-all or viewer-enabled build runs with its own prerequisites
- **THEN** the presence or absence of either starter leaves the reactor unchanged and Maven fetches no app sources

#### Scenario: Snapshot verification

- **WHEN** the recorded framework snapshot has been installed into a fresh Maven repository
- **THEN** each pinned app builds and launches separately from its own root against those exact artifacts
- **AND** verification records the app and framework commits, effective versions and results

### Requirement: Public starter acceptance

Causeway SHALL preserve documented independent stable clones and a usable release verification procedure.

#### Scenario: New developer clones a starter

- **WHEN** a developer builds and runs a stable starter outside Causeway with its documented tools and an empty cache
- **THEN** the Wicket application accepts its documented demo login without a framework checkout, custom Maven settings or frontend installation

#### Scenario: Release maintainer selects candidate sources

- **WHEN** the maintainer follows the release verification guide after the branch transition
- **THEN** the documented procedure locates both intended candidate revisions and retains access to historical release references
