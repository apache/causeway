# Track the authoritative release checklist

[Coordinated release roadmap](../README.md) · Step 3i-a

## Why

A release manager should be able to resume a quarterly release or hand it to another committer without reconstructing flags, approvals and completed work.

## What changes

- Run the release CLI in Python on the host behind the existing Bash entry point.
  Document the Python and YAML parser prerequisites for release commands only.
  Keep ordinary workspace operations independent of these dependencies and allow checklist inspection without Docker or an agent.
- Define the entire procedure in YAML under `procedures/release/` in the workspace, including steps that will initially be manual.
  Map stable step IDs to prerequisites, required inputs, execution mode, completion checks, approval gates, recovery instructions and links to the Committers’ Guide.
  Cover [prerequisites](../../../../antora/components/comguide/modules/ROOT/pages/release-process-prereqs.adoc), [preparation and voting](../../../../antora/components/comguide/modules/ROOT/pages/cutting-a-release.adoc), [verification](../../../../antora/components/comguide/modules/ROOT/pages/verifying-releases.adoc), [success](../../../../antora/components/comguide/modules/ROOT/pages/post-release-successful.adoc) and [failure](../../../../antora/components/comguide/modules/ROOT/pages/post-release-unsuccessful.adoc).
  Keep the guide as explanatory documentation and check coverage as either source evolves.
- Use stable identifiers such as `candidate.verify-core` and `vote.record-result` throughout.
  Validate dependencies and refer to named operations instead of embedding shell commands in YAML.
- Offer `./build.sh release start` to confirm release version, next snapshot, candidate number, Jira key and manager once.
  Derive branches, arguments and instructions from that context and the reviewed source pins.
  Use `status`, `next` and `explain` for read-only inspection, with `--json` for the [3j skill](../assist-release-managers/proposal.md).
  Use `done` to record confirmed manual outcomes and required evidence.
- Store human-readable YAML under `releases/<version>/` on the workspace release branch.
  Record the procedure revision, release context and shared preparation separately from each candidate's inputs, progress and evidence under `RC1/`, `RC2/` and so on.
  Record who completed each step, when, how and with what evidence.
  Automatically commit each completed step locally, limiting commits to the relevant release records.
  Leave pushes to the release manager and keep secrets, private evidence and raw logs outside Git.
- Keep workspace candidate tags immutable, including failed candidates.
  Append vote, publication and cleanup records in later commits.
  Continue to follow the existing component repository tagging procedures during the transition.
  After a failed vote and confirmed cleanup, use `./build.sh release candidate next` to carry forward applicable release preparation and start a fresh candidate.
- Leave execution, automatic evidence checks and invalidation to [3i-b](../execute-release-checks/proposal.md).

## Acceptance

Map all five guide chapters to checklist steps, including both vote outcomes and manual fallbacks.
Resume a simulated release from a second clone after an explicit push using only the recorded context.
Confirm inspection changes no files and a completion commit excludes unrelated edits.
Show that an unsuccessful RC1 leads to cleanup and a fresh RC2 with applicable preparation retained but verification, signing, staging and voting pending.
Preserve RC1 records and its workspace tag.
