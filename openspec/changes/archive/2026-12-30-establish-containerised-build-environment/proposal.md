# Establish a containerised build environment

[CAUSEWAY-4087](https://issues.apache.org/jira/browse/CAUSEWAY-4087) · [Roadmap step 3c](../../../planned-changes/coordinated-release/README.md)

## Why

A successful build on a maintainer’s laptop can depend on private Maven settings, cached snapshots or locally installed tools.
Before introducing standalone starters in step 4, prove that a contributor with Docker can verify core and the pinned viewer from clean inputs.

## What Changes

- Supply a versioned Linux build image from the proposed `apache/causeway-build-image` repository with its own CI and Dependabot coverage.
- Pin a tested image by digest in core and offer one optional launcher for core alone or core with the explicitly selected viewer.
- Bootstrap each verification in an empty Maven repository without host toolchains, private credentials or previously installed Causeway artifacts.
- Record the tool versions, selected inputs and test outcomes so maintainers can compare runs and diagnose failures.
- Preserve native Maven commands, profile selection and existing CI responsibilities.

## Capabilities

### New Capabilities

- `containerised-build-verification` covers core’s image selection, isolated execution, viewer input checks and reproducible verification evidence.

### Modified Capabilities

None.

## Impact

Core owns the launcher, its acceptance checks, contributor instructions and image pin.
The image project owns tool installation, versioning, publication and maintenance independently of the six release repositories.
No viewer code or submodule pin changes are required.
Step 8 adds application orchestration, step 8b introduces release credentials and step 9 coordinates publication.
