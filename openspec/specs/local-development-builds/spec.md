# local-development-builds Specification

## Purpose

Build edited Causeway snapshots for local consumers while keeping committed-source verification independent of developer caches.

## Requirements

### Requirement: Install a selected working tree

The launcher SHALL offer `./build.sh install` with an optional `--viewer` flag using the same pinned toolchain and bootstrap as verification.

#### Scenario: Core development

- **WHEN** a contributor installs core with tracked edits
- **THEN** the current contents of indexed files, including staged additions and excluding deletions, supply the build
- **AND** untracked files, the activation marker and optional checkouts stay outside the reactor

#### Scenario: Viewer development

- **WHEN** a contributor installs with `--viewer`
- **THEN** the launcher includes the current viewer checkout and its indexed working-tree edits exactly once and reports its revision
- **AND** a missing checkout fails before Maven with recovery instructions

### Requirement: Reusable development artifacts

Development installation SHALL reuse a dedicated checkout-local Maven repository available to downstream builds and report its location, logs and failure phase.

#### Scenario: Repeated installation

- **WHEN** an installation succeeds and is repeated
- **THEN** the next installation can reuse dependencies and a native Maven consumer can resolve the installed snapshots
- **AND** the build leaves host Maven settings, source files and Git state alone

#### Scenario: Clean verification after development

- **WHEN** a contributor runs either verification scope after installation
- **THEN** verification still uses committed inputs and a fresh repository without access to the development cache

### Requirement: Local build guidance

Contributor documentation SHALL explain selection, prerequisites, troubleshooting and recovery for Docker, native Maven and IntelliJ.

#### Scenario: Choose a local build

- **WHEN** a contributor follows the README and contributor guide
- **THEN** they can choose verification or development, reset the dedicated cache, consume snapshots and build natively without Docker
