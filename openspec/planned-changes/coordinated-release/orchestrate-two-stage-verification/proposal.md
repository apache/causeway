# Automate two-stage builds and integration CI

[Coordinated release roadmap](../README.md) · Step 8 · Causeway

## Why

Independent consumers reveal packaging and dependency errors that a shared Maven reactor can hide.

## What Changes

- Provide one documented entry point for selected local builds and complete verification.
- Install framework artifacts first, then invoke each selected app independently using the same isolated local Maven repository.
- Verify the resolved parent, BOM and viewer versions against the intended build.
- Exercise default and optional viewer combinations, distinguishing unavailable prerequisites from failed tests.
- Run separate scheduled jobs for pinned revisions and latest development branches.
- Report exact SHAs and failures to the owning repository without blocking ordinary core PRs.
- Require the relevant integration checks for pin updates and full verification for releases.

## Acceptance

Demonstrate that a broken viewer is visible without blocking a core PR, a broken pin update fails and a missing artifact cannot be masked by a warm cache.
Run the complete build from a directory without Git metadata.
