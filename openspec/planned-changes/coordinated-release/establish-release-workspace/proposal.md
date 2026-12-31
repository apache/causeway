# Establish a dedicated release workspace

[Coordinated release roadmap](../README.md) · Step 3g · apache/causeway-workspace and apache/causeway-build-image

## Why

A release manager needs a predictable host layout for a quarterly release without disturbing development checkouts.
A workspace tag should identify the reviewed inputs without requiring a new image each time a repository advances.

## What Changes

- Create `apache/causeway-workspace` as a Git superproject with a thin root launcher, `build-image.lock`, `.gitmodules`, release metadata and setup instructions.
  Use the [3f image interface](../../../changes/archive/2026-12-31-move-build-logic-into-image/proposal.md) for orchestration.
- Support cloning into a fresh directory per release and running `./build.sh init` to initialise recorded revisions recursively on the host.
  Start with `repos/causeway`, its nested viewer and `repos/causeway-antora`.
  Add the four application submodules in steps 4–6.
- Prepare ignored, separate `publishing/causeway-site-staging` and `publishing/causeway-site-production` checkouts on `asf-staging` and `asf-site`.
  Allow source-only verification without write access or publishing checkouts.
- Implement `status` and an explicit `update` for release preparation.
  Show expected and actual commits, dirty state, the image digest and proposed changes.
  Follow core's viewer gitlink, preserve local edits and stop on wrong remotes, divergent work or missing inputs.
  Never advance a candidate tag or commit new pins automatically.
- Ignore caches, logs and generated outputs.
  Retain release evidence and recovery information outside disposable state.
  Keep credentials out of workspace metadata and ordinary commands.

## Acceptance

Initialise from an empty host directory and repeat without changes.
Demonstrate recovery from interrupted initialisation and refusal to overwrite a dirty checkout.
Advance a test branch, then reproduce a tagged workspace in a second clone with unchanged recursive pins and image digest.
Show the two publishing branches remain independent and ordinary core development works without the workspace.
