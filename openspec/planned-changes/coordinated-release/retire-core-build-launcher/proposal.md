# Move container verification to the workspace and retire the core launcher

[Coordinated release roadmap](../README.md) · Step 3h · Causeway, causeway-workspace and causeway-build-image

## Why

Developers can use host Git checkouts, IntelliJ and Maven for both core and viewer development.
The release workspace can provide reproducible container verification without asking core to maintain a second launcher.

## What Changes

- After [step 3g](../establish-release-workspace/proposal.md), bring forward core and viewer verification from [step 8](../orchestrate-two-stage-verification/proposal.md).
  Use the workspace launcher, its image lock and the image commands directly.
  Keep core's viewer gitlink and test expectations authoritative.
- Prove the replacement in workspace CI before removing the [experimental 3e workflow](../../../changes/archive/2026-12-31-add-parallel-container-ci/proposal.md).
  Retain manual and scheduled checks, separate core and viewer outcomes, exact input revisions, test evidence and failure logs.
  Exercise current core main with its pinned viewer as well as the workspace pins so a stale workspace cannot hide a regression.
  Leave the existing primary core CI and its supporting scripts unchanged.
- Remove core's root `build.sh`, its image lock and obsolete launcher and workflow tests.
  Retain equivalent coverage in the owning repositories and check for other consumers before removal.
  Update the README, contributor guide and affected OpenSpec requirements together.
- Document how to test working edits and install snapshots using native Maven, including bootstrap, optional viewer selection and downstream consumption.
  Direct release managers to the workspace for clean verification.

## Acceptance

Demonstrate successful core and combined builds from a workspace clone with no dependency on core's launcher.
Show a viewer failure leaves the core result visible and does not block normal core pull requests.
Verify ordinary development in a standalone core clone without Docker or a workspace.
Confirm the primary core CI definition is unchanged.
