# OpenSpec workflow

These rules apply when using OpenSpec.
Use the local skills under `.agents/skills/` and the [commit conventions](commit-messages.md).
Keep repository-specific instructions under Local Workflow Customizations when updating skills.
Write Markdown prose with one sentence per source line, blank lines between paragraphs and intact table rows.

## Planning

Keep one active change per worktree.
Consult current capability specs and relevant archived proposals and designs before proposing.
Leave unrelated drafts in `openspec/planned-changes/` intact.
Before a fresh proposal or oneshot, consider compacting a long or drifting session after capturing outstanding decisions.
Keep implementation tasks free of workflow actions such as commits, review, sync and archive.

Use CLI paths when available.
For local OpenSpec 1.3, use `changeDir` from instructions or `openspec/changes/<name>/` as `changeRoot` and its parent as `planningHome.changesDir`.
When `artifactPaths` is missing, resolve each status artifact's `outputPath` relative to that root and expand globs to existing files for `existingOutputPaths`.
Use apply's `contextFiles` when supplied.
Never write to a literal glob or assume a missing JSON field means there are no delta specs.
Check CLI help for version-dependent commands and flags.
If a requested external store is unsupported, report that limitation and do not substitute the local tree.

## Proposal Commit

Before implementation starts, inspect the index, working tree, untracked files, branch history and remote refs.
Combine consecutive unpushed planning-only commits at the tip and pending planning edits into one `proposes <change-name>` commit.
Include only this change's planning files and directly related draft promotions or roadmap edits.
Stop at code, another change, main specs, archives, merges, a shared commit or uncertain publication status.
Check remote containment with `git branch -r --contains <sha>` and account for stale or incomplete refs.
Leave a single clean proposal commit intact.
If there is nothing to consolidate, commit only outstanding planning edits.

Before rewriting, verify that the entire range and index are in scope and record the original tip for recovery.
With a clean tree apart from the selected planning files, a soft reset to the parent of the range followed by a scoped commit can consolidate the proposal.
List consolidated summaries in the body and verify the resulting tree.
If unrelated edits would be included, isolate them or ask before proceeding.
Never rewrite published history unless explicitly requested.
On resume after implementation starts, keep task updates, manual tests and review reports out of proposal consolidation.

## Reviewable Implementation Commits

Order commits by dependency.
Separate refactoring, additions and behaviour changes using the kinds in the commit standard.
Split mixed edits to a file into intermediate versions and include tests with the code they exercise.
Compile each affected implementation commit including test sources using AGENTS.md.
Check each as it is created or use an isolated worktree at each revision.
Fold follow-up fixes into their originating commits only while private and safe to rewrite.
Otherwise add a focused commit.
Recheck rewritten commits and verify the final tree is the one tested.
Commit task ticks, updated artifacts and the manual testing pack separately from code.

## Manual Testing Pack

During apply, maintain `manual-tests.md` beside `tasks.md` outside the schema.
Give prerequisites, affected modules, launch or test commands, concrete data and any required cleanup.
Use an appropriate Causeway consumer such as a demo application, REST client or integration test fixture.
For changes without a UI, give reproducible checks of the observable contract or tooling.

Number independent scenarios `MT-1`, `MT-2` and so on.
Link each to its requirement and any relevant behaviour change.
Include **Given** (data and setup), **When** (steps), **Then** (specific expected results) and a blank `Result:` line.
Include data discovery queries or scripts where useful.
Cover every requirement and every `(change)` commit and identify checks for preserved behaviour.
Mark expectations not exercised in the running system as *unverified*.
Recheck coverage after every fix and preserve tester annotations.
If nothing needs editing, report “manual tests reviewed, no change needed”.

## Independent review

After apply and before archive, have a second agent run `openspec-review` on the selected change by default.
Give the reviewer the change name and baseline context and let it independently inspect the evidence.
The reviewer writes only `review.md` in the change directory.
The coordinating agent commits the report separately and does not push unless asked.
If independent review is unavailable, explain the limitation and ask whether to wait, use a disclosed self-review or skip review.
Respect explicit opt-outs.

Reuse a report only if its baseline, reviewed revision and scope still cover the current implementation, requirements and manual tests.
Check Git history and local changes since that revision, ignoring report-only edits.
A report commit alone does not invalidate review.
Address in-scope regressions and unmet requirements, or obtain a disposition from the user before archiving.
Return fixes through apply, revisit manual coverage and refresh review before archive.
Preserve prior findings and dispositions.
Pre-existing defects alone do not block archive.
Report unresolved verification gaps.

## Archive

Select the sole active change automatically.
Confirm incomplete artifacts or tasks with the user.
Commit outstanding scoped work using the phase rules above, then check review currency.
Run applicable validation from AGENTS.md unless declined.
Ask before proceeding on failure and disclose checks that could not run.
Always merge delta specs directly into main specs before moving the change.
Validate affected specs and commit the synced specs and dated archive together, preserving both reports when present.
