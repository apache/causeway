## ADDED Requirements

### Requirement: Core consumes the shared distribution

Core SHALL ship the reviewed skills, standards, notices and reproducible lock as ordinary files and keep local verification guidance under its own control.

#### Scenario: Adopt the existing core files

- **WHEN** core adopts the pilot revision
- **THEN** the existing matching skills, auxiliary resources and standards retain their content and modes
- **AND** the managed inventory and lock match the standalone viewer pilot at the same source revision
- **AND** a repeat application produces no changes

### Requirement: Core harness discovery

Core SHALL expose each shared skill once in Codex and Pi in a fresh clone without a global Causeway installation.

#### Scenario: Verify core discovery and local instructions

- **WHEN** either harness starts at the core root and exercises exploration and review
- **THEN** all nine pilot skills are discoverable exactly once and the shared references resolve locally
- **AND** verification follows core's own instructions

#### Scenario: Retire redundant links safely

- **WHEN** a legacy discovery or standards link is removed
- **THEN** both harnesses retain the expected discovery and reference resolution
- **AND** existing Pi prompts, notes and extensions remain available

#### Scenario: Switch to the nested viewer

- **WHEN** either harness starts in the viewer candidate nested in a disposable core pilot checkout
- **THEN** the viewer's shared skills are discoverable once and its local verification instructions apply
- **AND** the pilot leaves core's recorded viewer revision unchanged
