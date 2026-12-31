# Track the authoritative release checklist

[Coordinated release roadmap](../README.md) · Step 3i

## Why

A release manager should be able to resume a quarterly release or hand it to another committer without reconstructing flags, approvals and completed work.

## What changes

- Version the authoritative procedure under `procedures/release/` in the workspace.
  Map stable step IDs to prerequisites, required inputs, execution mode, completion checks, approval gates, recovery instructions and links to the Committers’ Guide.
  Cover [prerequisites](../../../../antora/components/comguide/modules/ROOT/pages/release-process-prereqs.adoc), [preparation and voting](../../../../antora/components/comguide/modules/ROOT/pages/cutting-a-release.adoc), [verification](../../../../antora/components/comguide/modules/ROOT/pages/verifying-releases.adoc), [success](../../../../antora/components/comguide/modules/ROOT/pages/post-release-successful.adoc) and [failure](../../../../antora/components/comguide/modules/ROOT/pages/post-release-unsuccessful.adoc).
  Keep the guide as explanatory documentation and check coverage as either source evolves.
- Offer `./build.sh release` commands for `start`, `status`, `next`, `explain`, `done` and `run`.
  Confirm release and next snapshot versions, candidate number, Jira key and manager once.
  Derive command arguments from that context and reviewed pins.
  Inspection never executes a step.
- Commit human-readable, non-sensitive records under `releases/<version>/` on a workspace release branch.
  Identify the procedure revision and record who completed each step, when, how and with what evidence.
  Keep release-wide preparation separate from per-candidate records such as `RC1/`.
  Leave secrets, private evidence and raw logs outside Git.
- Start with manual completion and existing verified operations.
  Use the image for deterministic execution of automated procedures.
  Record automated completion only after successful checks and require explicit approval before external writes.
  Invalidate dependent checks after input changes and keep prior evidence for audit.
  Preserve candidate tags and add vote, publication and cleanup records in subsequent commits.

## Acceptance

Resume a simulated release in a second clone using only the recorded context.
Show that an unsuccessful RC1 leads to cleanup and a fresh RC2 with release-wide preparation retained but verification, signing, staging and voting pending.
Demonstrate that changed inputs invalidate affected results and incomplete approvals block publication.
