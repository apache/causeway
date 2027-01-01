# Move build logic into the image

[CAUSEWAY-4087](https://issues.apache.org/jira/browse/CAUSEWAY-4087) · [Roadmap step 3f](../../../planned-changes/coordinated-release/README.md)

## Why

Core currently packages the Maven sequence, source staging and viewer test checks while the Docker image provides tools.
The upcoming release workspace needs those same procedures without maintaining a second implementation or requiring a particular developer checkout layout.

## What Changes

- Package a versioned command interface and the current core and viewer build procedures in `apache/causeway-build-image`.
- Reduce root `build.sh` to a host adapter for Git input transport, immutable image selection, Docker execution and host output paths.
  Remove the host Python requirement for development installation.
- Preserve `./build.sh verify` and `./build.sh install` with optional `--viewer`, including their different source and repository rules.
- Publish and verify the new image before adopting its digest in core.
  Keep the existing commands, native Maven, IntelliJ and the independent 3e workflow working throughout the transition.

## Capabilities

### New Capabilities

- `image-build-commands` defines the boundary between the host shim and versioned procedures, compatibility checks and diagnostics.

### Modified Capabilities

None.
The existing verification, local development and parallel CI requirements continue to apply.

## Impact

This proposal in core coordinates both repositories.
The image project owns executable procedures, packaging and image-level tests.
Core owns its thin shim, image lock, regression tests and contributor guidance.
No existing Actions workflows in core, release credentials, application checkouts or viewer pins change.
[Step 3g](https://github.com/apache/causeway-workspace/blob/main/openspec/changes/archive/2026-12-31-establish-release-workspace/proposal.md) introduces the dedicated workspace.
Application orchestration, site generation and release automation follow in later changes.
