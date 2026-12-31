# Automate two-stage builds and integration CI

[Coordinated release roadmap](../README.md) · Step 8 · Workspace and build image

## Why

Extend the [core and viewer checks from step 3h](../../../changes/archive/2026-12-31-retire-core-build-launcher/proposal.md) to the four standalone applications.
Independent consumers reveal packaging and dependency errors that a shared Maven reactor can hide.

## What Changes

- Expose `./build.sh verify all` and selected application builds through the workspace shim.
- Package orchestration in the image, consuming the workspace gitlinks and nested viewer pin at runtime.
- Install framework artifacts first, then invoke each selected app independently using the same isolated local Maven repository.
- Verify the resolved parent, BOM and viewer versions against the intended build.
- Exercise default and optional viewer combinations, distinguishing unavailable prerequisites from failed tests.
- Run separate workspace CI jobs for pinned revisions and latest development branches without advancing pins automatically.
- Report exact SHAs and failures to the owning repository without blocking ordinary core PRs.
- Require the relevant integration checks for pin updates and full verification for releases.

## Acceptance

Demonstrate that a broken viewer is visible without blocking a core PR, a broken pin update fails and a missing artifact cannot be masked by a warm cache.
Run the complete build from a directory without Git metadata.
