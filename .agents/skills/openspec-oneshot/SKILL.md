---
name: openspec-oneshot
description: Run or resume a change through proposal, implementation, independent review, verification, spec sync and archive.
license: MIT
compatibility: Requires openspec CLI.
metadata:
  author: local
  version: "1.1"
  inventedHere: true
---

# OpenSpec oneshot

## Local Workflow Customizations

Follow AGENTS.md and `.agents/standards/openspec-workflow.md`.
Use the named skills in sequence, passing the same change and store throughout.
Apply their selection, commit and verification rules at each stage.
Show the current change and stage as you work.
Resume from evidence on disk and in Git, even when all task boxes are ticked.

### 1. Select or resume

For a named store, use the proposal skill's store selection instructions first.
Run `openspec list --json` and inspect Git status and recent history.
Resume the named or sole active change when requested or when given no new description.
Ask which change to resume if ambiguous.
Keep one active change per worktree and decline to start a different change in an occupied worktree.

On a resume with no active change, check the matching dated archive and synced specs.
Finish a pending scoped archive commit if the move succeeded but the commit did not.
Report an already committed archive as complete.
If the target is unclear, ask for its name without creating a new change.

### 2. Plan

For a fresh request, use `openspec-propose` with the original description.
For an active change, inspect `openspec status --change "<name>" --json` and finish missing planning artifacts with the same skill.
Use `openspec-update-change` for revisions to existing artifacts.

### 3. Apply

Inspect `openspec instructions apply --change "<name>" --json`, the worktree and commit history.
Use `openspec-apply-change` for pending tasks or unfinished implementation checkpoints.
Check the proposal commit, implementation commits, compilation, task updates and manual testing pack before moving on.
Keep completed tasks intact on resume.

### 4. Independent review

Follow Independent review in the workflow standard.
Have a second agent run `openspec-review` unless a current independent report exists or the user opts out.
Commit the report separately, including a pending report from an interrupted run.
Resolve regressions and requirement gaps or obtain user dispositions.
After fixes repeat the relevant apply checks and refresh review.

### 5. Verify and archive

Run `openspec-archive-change` with the existing review outcome.
On interrupted sync compare the current main specs with the deltas and finish only outstanding edits.
Validate, move and commit the archive with its synced specs.
Leave unrelated work untouched.

### Reporting

On a blocker, state the change, stage, reason and what is needed to resume.
On success, report commits, validation results and limits, review outcome, sync status and archived paths for manual tests and review when present.
