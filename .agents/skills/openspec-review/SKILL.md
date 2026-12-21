---
name: openspec-review
description: Independently review an active OpenSpec implementation before archive or on request and record regressions and existing defects separately in review.md
---

# OpenSpec review

Review the implementation as a code reviewer.
Report concrete, actionable problems the author would reasonably fix.
Trace the triggering inputs through affected callers and tests.
Skip speculative failures, intentional behaviour changes and style preferences.
Give each independent finding a short imperative title, a priority (P0 urgent, P1 high, P2 normal, P3 low), a precise source location, impact and a focused fix or regression test.
Order by priority within each section.

## Local Workflow Customizations

Follow `.agents/standards/openspec-workflow.md` for Markdown style, workflow rules and CLI path fallbacks.

As reviewer, perform the review directly without delegating again.
The coordinator handles any workflow commit.

1.
   Use the named active change or the sole active change from `openspec list --json` or `openspec/changes/`.
   Exclude archives and planned changes.
   Ask if the target is ambiguous.
   Read the proposal, design, delta specs, tasks and manual tests where present.
2.
   Establish the baseline from the requested comparison or Git history.
   Locate the proposal and implementation commits and verify the parent before the change or the appropriate merge base.
   Include all relevant commits and local edits, including untracked files, unless given a narrower scope.
   Exclude unrelated work.
   Consult `openspec/specs/` for current requirements and `openspec/changes/archive/` for prior changes.
3.
   Compare each failing scenario against that baseline, including unchanged helpers reached by changed callers.
   Identify the introducing diff for a regression.
   If the same input already failed, describe any remaining defect separately, even when the change partially fixes it.
   If the change worsens an existing issue, isolate the additional harm.
   Flag any unmet new requirement even when the underlying defect predates the change.
   Put unresolved attribution or reachability questions under verification gaps.
4.
   Write or refresh `openspec/changes/<name>/review.md` alongside `manual-tests.md`, even if the manual pack is absent.
   Preserve human annotations and dispositions.
   Recheck previous findings and mark resolved ones.
   Keep this report outside the OpenSpec schema.
   Leave code, tasks, manual tests and Git history untouched unless asked.

Include the change name, review mode (independent or self-review), baseline, reviewed revision and local scope, then these sections:

- **Regressions introduced by this change** — show before and after behaviour and point to the smallest relevant changed lines.
- **Pre-existing defects** — give baseline evidence, remaining impact and any overlap with a requirement so the owner can decide whether to defer.
- **Verification and open questions** — record checks actually run, unverified assumptions and any new requirement gaps unrelated to regressions.

Use repository-relative paths with line numbers.
Explicitly say when a category has no findings.
Finish in chat with the report path, separate counts, and any material verification limits.
Existing defects alone do not constitute a regression.
