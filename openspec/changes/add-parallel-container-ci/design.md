## Context

[Step 3c](../archive/2026-12-30-establish-containerised-build-environment/design.md) supplies isolated verification.
[Step 3d](../archive/2026-12-30-consolidate-local-builds/design.md) reserves installation for development caches and local edits.
The existing main workflow has a broader module selection and a different Java and Maven configuration.

## Goals / Non-Goals

Compare both verification scopes with local builds and existing CI without changing branch protection or the existing pipelines.
Exclude publication, development installs, dependency caches and automatic PR checks.

## Decisions

Use a standalone workflow with manual dispatch on the default branch and a weekly Tuesday run at 04:23 UTC.
An off-hour weekly schedule limits shared runner use.
A two-entry matrix with fail-fast disabled gives each scope its own Linux runner and preserves the other result on failure.
Check out the event SHA with read-only permissions and no persisted credentials.
Only the viewer job initialises the public submodule at its gitlink.
Use the existing launcher and committed image lock with no local override.

Capture combined stdout and stderr with pipeline failure propagation.
Run reporting and upload after success or failure.
Keep concise scope and timing information in job summaries and retain separate raw logs for seven days.
Use a maintainer comparison checklist because existing CI may not run at each scheduled time.
Match by commit and distinguish the different toolchains and profiles.

## Risks / Trade-offs

A hosted runner can fail before checkout or during public downloads.
Record checkout failures in the Actions step log and preserve the verification log whenever the command starts.
[GitHub Actions event rules](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows) require the workflow on the default branch before hosted acceptance.
Keep hosted trials outstanding until genuine dispatch and schedule evidence exists.
