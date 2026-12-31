# shared-agent-skills Specification

## Purpose

Maintain a traceable source of shared Causeway skills and standards while preserving each consuming repository’s local instructions.

## Requirements

### Requirement: Traceable shared skill source

The shared repository SHALL maintain skills and standards under `skills/` and `standards/` with documented provenance, licence information and a contribution procedure.

#### Scenario: Inspect the initial import

- **WHEN** a maintainer compares the seed with its documented Causeway revision
- **THEN** all nine skills, their supporting files and both standards match the recorded directories
- **AND** documentation distinguishes upstream metadata from local workflow additions and explains how to propose a shared fix

### Requirement: Consumer-owned project instructions

The shared files SHALL resolve their workflow references under a consumer's `.agents/` directory and defer project-specific verification to the consumer's `AGENTS.md`.

#### Scenario: Check the seed in an independent checkout

- **WHEN** the two directories are copied under `.agents/` alongside local project instructions
- **THEN** routed skills, skill resources and shared standard references resolve without core or harness symlinks
- **AND** the project's validation instructions and existing core installation remain unchanged

### Requirement: Deterministic skill distribution

The shared repository SHALL provide `scripts/sync.sh` to preview or explicitly apply one locally available source commit to one consumer checkout.

#### Scenario: Use consumer defaults

- **WHEN** a maintainer runs the script without arguments at a consumer worktree root
- **THEN** it previews changes for the current directory using the shared repository's local `main` and reports its full commit ID
- **AND** it leaves the consumer unchanged even when another branch is checked out in the source repository

#### Scenario: Preview reviewed inputs

- **WHEN** a maintainer overrides the defaults with `--revision` and `--target` without requesting application
- **THEN** the tool reports the planned path and lock changes without modifying the consumer
- **AND** edits and untracked files in the source checkout do not affect the result

#### Scenario: Reject unavailable or unsafe inputs

- **WHEN** the chosen revision is unavailable, the target is invalid or the source payload is incomplete or contains unsupported entries
- **THEN** the command exits unsuccessfully with a diagnostic before changing any consumer file

#### Scenario: Adopt ordinary files

- **WHEN** an explicit application encounters absent or identical files on first adoption
- **THEN** it installs missing skills, nested resources, standards and distribution notices under `.agents/` and adopts identical files
- **AND** a fresh clone contains those ordinary files without access to the shared checkout, a submodule or a synchronisation command

#### Scenario: Apply a reviewed revision

- **WHEN** the shared branch advances after preview and the maintainer passes the previewed commit ID with `--revision` and `--apply`
- **THEN** the payload and lock use exactly the previewed commit

### Requirement: Optional harness links

The tool SHALL keep canonical skills under `.agents/skills/` and manage compatibility links only for explicitly selected harnesses or a selection already recorded in the lock.

#### Scenario: Adopt without compatibility links

- **WHEN** a consumer first adopts the skills without `--harness`
- **THEN** the tool creates no compatibility links and leaves existing harness directories and symlinks untouched

#### Scenario: Opt into Claude Code links

- **WHEN** a maintainer applies `--harness claude`
- **THEN** the tool creates a relative link under `.claude/skills/` for each shared skill and records the selection, paths and targets in the lock
- **AND** later updates without the flag maintain those links and retire only unchanged obsolete managed links

#### Scenario: Reject unsafe compatibility changes

- **WHEN** the requested harness is unknown, a link path is already occupied by unmanaged content, a parent is symlinked or a managed link was changed locally
- **THEN** preview and application fail before changing the consumer and identify the conflict

### Requirement: Reproducible consumer lock

The tool SHALL record the canonical source, resolved full commit ID, format version and sorted managed paths with content hashes and file modes in `.agents/upstream.lock`.

#### Scenario: Repeat synchronisation

- **WHEN** equivalent consumers adopt the same revision from different checkout paths
- **THEN** their lock bytes and managed contents match
- **AND** repeating the operation on an unchanged consumer succeeds without rewriting files

#### Scenario: Detect invalid ownership data

- **WHEN** an existing lock cannot be verified against its original source revision or a tracked lock is missing
- **THEN** the tool rejects the update without writing and identifies the problem

### Requirement: Preserve consumer ownership

The tool SHALL check all affected paths before applying changes and SHALL preserve independent local files and Git staging decisions.

#### Scenario: Update or roll back

- **WHEN** the maintainer selects a newer or older revision with changed, renamed or removed files
- **THEN** only unchanged previously managed files may be replaced or removed
- **AND** local additions, project instructions, OpenSpec artifacts, unmanaged harness configuration, the Git index and refs remain unchanged

#### Scenario: Reject a conflicting plan

- **WHEN** any affected path has a conflicting local edit, deletion, staged change, unsafe symlink or path collision
- **THEN** preview and application return nonzero and identify the affected path and reason
- **AND** neither operation writes any changes, including otherwise valid additions and lock updates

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
