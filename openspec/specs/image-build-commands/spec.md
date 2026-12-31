# image-build-commands Specification

## Purpose

Run core and optional viewer builds through a versioned image while keeping source selection, cache isolation and build outcomes visible to contributors and CI.

## Requirements

### Requirement: Versioned image commands

The build image SHALL supply a versioned command interface for core and optional viewer verification and installation.
Core SHALL retain a thin launcher and select a compatible immutable image without requiring a workspace, build-image checkout or host Python installation.

#### Scenario: Invoke a supported build

- **WHEN** a contributor invokes `./build.sh verify` or `./build.sh install` with or without `--viewer`
- **THEN** the image performs the bootstrap, explicit reactor selection and Maven goals for the chosen scope
- **AND** the host needs no Maven, Java, Node or Python installation for that invocation

#### Scenario: Reject an incompatible image

- **WHEN** the selected image lacks the required command interface
- **THEN** the launcher fails before building, identifies the image and required interface and gives recovery guidance
- **AND** no alternate tag or local implementation is silently selected

### Requirement: Isolated input handling

The image and launcher SHALL preserve the separate committed and development input contracts without granting Maven access to the developer checkout.

#### Scenario: Verify a pinned checkout

- **WHEN** verification runs with edits, ignored markers and a populated development cache
- **THEN** the image receives only the selected committed sources and uses a fresh Maven repository
- **AND** combined verification rejects an absent or mismatched viewer before Maven starts

#### Scenario: Install development sources

- **WHEN** installation selects core or core and the current viewer working tree
- **THEN** image-owned staging includes current indexed file contents and excludes deletions, untracked files, the marker and unselected repositories
- **AND** the build can reuse the checkout-local Maven repository for downstream consumers without modifying source files

#### Scenario: Invalid staging input

- **WHEN** source selection encounters unresolved index entries, a directory symlink escape or an incomplete transfer
- **THEN** installation fails before Maven can consume partial inputs and identifies the problem

### Requirement: Observable build outcomes

The image SHALL enforce verification outcomes and expose source identities, image digest, platform, tool versions, reactor selection, timing and test evidence to the existing launcher and CI logs.

#### Scenario: Required viewer tests absent

- **WHEN** combined verification lacks valid suite expectations or a required Node execution or Java module has no executed tests
- **THEN** the command fails with a diagnostic identifying the missing evidence even if Maven returned success

#### Scenario: Build fails or launcher changes

- **WHEN** a container command fails or the host launcher is edited while Docker runs
- **THEN** the host retains the diagnostic log and propagates the running command's result without executing appended shell text
