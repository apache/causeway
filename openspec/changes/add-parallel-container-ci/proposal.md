# Introduce parallel containerised CI

[Coordinated release roadmap](../../planned-changes/coordinated-release/README.md) · Step 3e · Causeway

## Why

A separate workflow lets maintainers compare the containerised build with existing CI before considering any migration.
It also exercises the [local commands](../archive/2026-12-30-consolidate-local-builds/proposal.md) on clean hosted runners.

## What Changes

- Add a standalone workflow `.github/workflows/ci-container-verify.yml` with manual dispatch and scheduled runs on the default branch.
- Run independent jobs for `./build.sh verify` and `./build.sh verify --viewer` at the same core revision using the pinned image.
  Initialise the pinned viewer only in the combined job.
- Keep each Maven repository fresh and run without publication credentials.
- Report the image digest, source revisions, tool versions, timings, reactor summaries, test outcomes and diagnostic logs for each job.
- Compare results with existing CI for the same revision and record differences in toolchains, profiles and cache use that affect the comparison.

Leave existing workflows, their supporting scripts and required checks unchanged.
Keep the new jobs off the PR merge path.
Consult the committer responsible for existing CI before proposing changes to it.

## Capabilities

### New Capabilities

- `parallel-container-ci` covers optional hosted verification, isolated scopes and comparative evidence.

### Modified Capabilities

None.

## Impact

Add one Actions workflow, focused checks and contributor instructions.
Only manual dispatches and scheduled runs consume hosted runner time.

## Acceptance

Demonstrate one manual run and one scheduled run.
Compare both jobs with local verification of the same inputs.
In a controlled trial, show that a viewer failure is visible while the core job completes independently and existing PR checks remain unaffected.
