# Consolidate local build procedures and documentation

[Coordinated release roadmap](../../../planned-changes/coordinated-release/README.md) · Step 3d · Causeway

## Why

Contributors need to know when to use a clean verification of committed sources and when to build local edits with reusable dependencies.
Step 3c introduced a new [launcher](../../../../build.sh) with a clean verification path.

## What Changes

- Review the [retired launcher](../../../../retired/scripts/build.sh) and the history of its retirement under CAUSEWAY-3892 before deciding which options remain useful.
- Consolidate local Maven bootstrapping, profile selection and diagnostics behind the step 3c launcher.
- Keep `./build.sh verify` and `./build.sh verify --viewer` isolated from developer caches, markers and working tree changes.
- Provide an explicit cached development path `./build.sh install` with optional `--viewer`.
  Specify which edits it builds, where artifacts and logs go, how downstream consumers use the installed artifacts and how to reset the cache.
- Update the root README and [contributor guide](../../../../antora/components/conguide/modules/ROOT/pages/building-apache-causeway.adoc) with prerequisites, examples and troubleshooting for Docker, native Maven and IntelliJ users.

Keep existing CI workflows and their supporting scripts unchanged.
Leave site generation, application orchestration and release credentials outside this step.

## Capabilities

### New Capabilities

- `local-development-builds` covers working-tree installation, dependency reuse and local build guidance.

### Modified Capabilities

None.

## Impact

The launcher, local-only container tooling, ignore rules and contributor documentation change.
Development installation requires host Python 3 and a Docker engine with access to the checkout-local cache.

## Acceptance

Follow the instructions in a fresh checkout, first without the viewer and then with it selected.
Demonstrate that a second development build reuses downloads and that a local edit is included as documented.
Show that clean verification still ignores the edit and cannot consume a snapshot from the development cache.
Check native Maven and IntelliJ workflows remain usable without Docker.
