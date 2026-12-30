# containerised-build-verification Specification

## Purpose

Let contributors verify committed core sources alone or with the pinned viewer using a public build image and an isolated Maven repository.

## Requirements

### Requirement: Repeatable image selection

Core SHALL provide an optional verification command that selects a reviewed image by immutable digest and reports its platform, tool versions and source revisions.

#### Scenario: Reproduce a verification run

- **WHEN** two contributors verify the same committed core revision and scope on the same supported platform
- **THEN** both use the image digest recorded by that revision and report the same source inputs
- **AND** neither needs a host JDK, Maven, Node installation or private registry credentials

#### Scenario: Pinned image unavailable

- **WHEN** Docker cannot resolve the recorded digest locally or from the registry
- **THEN** verification fails with the requested image reference and does not substitute a floating tag

### Requirement: Explicit reactor selection

The launcher SHALL preserve the native Maven selection contract and choose the container reactor explicitly without changing the developer checkout.

#### Scenario: Verify core alone

- **WHEN** a contributor runs `./build.sh verify` with the viewer absent, present or locally selected by marker
- **THEN** the default core reactor completes clean verification without selecting or fetching the viewer
- **AND** native builds retain their existing marker and profile behaviour

#### Scenario: Verify the pinned viewer

- **WHEN** a contributor runs `./build.sh verify --viewer` with the recorded viewer revision checked out
- **THEN** the combined reactor selects the viewer aggregator once and runs clean verification including viewer tests
- **AND** the report identifies the viewer revision and test outcomes

#### Scenario: Viewer checkout missing or mismatched

- **WHEN** combined verification lacks a checkout at the recorded gitlink
- **THEN** the launcher stops before Maven and explains how to initialise or correct the checkout
- **AND** the launcher leaves the checkout and pin unchanged

### Requirement: Isolated verification

Each invocation SHALL bootstrap the supplemental model from source in an empty Maven repository and use that repository for validation and clean verification without host caches, private settings or release credentials.

#### Scenario: Verify from a clean environment

- **WHEN** verification runs twice with a populated host Maven cache and private host settings
- **THEN** each run starts with a fresh home and repository and uses only its own bootstrap artifacts and public downloads
- **AND** generated files stay outside the source checkout

#### Scenario: Failed build

- **WHEN** bootstrap, validation or a test fails
- **THEN** the launcher exits unsuccessfully, identifies the failed phase and retains diagnostic output
- **AND** disposable state is discarded without publishing artifacts
