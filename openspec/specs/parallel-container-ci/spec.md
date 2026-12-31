# parallel-container-ci Specification

## Purpose

Compare core and viewer verification on hosted runners with local builds and existing CI while keeping pull request checks independent.

## Requirements

### Requirement: Optional hosted verification

A standalone workflow SHALL run on manual dispatch and a schedule on the default branch without adding push or pull request checks or modifying the existing pipelines.

#### Scenario: Start a comparison

- **WHEN** either supported event runs on the default branch
- **THEN** independent Linux jobs use the same event revision and committed image digest for core and combined verification
- **AND** the workflow requires no publication credentials or shared dependency cache

#### Scenario: Viewer failure

- **WHEN** checkout or verification of the pinned viewer fails
- **THEN** the combined job fails visibly and the core job can finish independently without initialising the viewer

### Requirement: Comparable run evidence

The workflow SHALL expose scope-specific timing, inputs, reactor and test results and retain diagnostic logs for comparing hosted and local builds.

#### Scenario: Inspect verification

- **WHEN** a verification command succeeds or fails
- **THEN** the job reports its scope, revision, outcome and elapsed time and retains the command log with available image, toolchain, source, reactor and test evidence
- **AND** the contributor guide describes how to reproduce the scope and compare the same revision with existing CI
