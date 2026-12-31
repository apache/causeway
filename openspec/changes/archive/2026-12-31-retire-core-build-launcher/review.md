# Independent review of retire-core-build-launcher

Reviewed core `56070e871c8..aa31b7749c1` and the companion causeway-build-image README change `2de2fc8..e844ff9`.
The core baseline is the parent of proposal `a3937a55e99`.
Both worktrees were clean at review start.

## Regressions introduced by this change

None found.
The five deletions at `0128c8222c3` match the retirement scope.
The only remaining active core documentation invocations of build.sh are in `antora/components/conguide/modules/ROOT/pages/building-apache-causeway.adoc:184-188` after entering the workspace.
The image instructions in `README.md:76-90` also select that workspace.

## Pre-existing defects

None identified in the affected paths.

## Verification and open questions

No open requirement gaps.
Strict OpenSpec validation, Git whitespace checks in both repositories and Bash syntax for ln-tooling-jar.sh passed.
A baseline comparison confirmed the primary workflows, retained CI scripts, root POM, viewer gitlink and test expectations are unchanged.
The workspace help supports both documented verification scopes and explicit commit replay.
I checked the workflow matrix in causeway-workspace at `997d159` and the recorded [hosted run](https://github.com/apache/causeway-workspace/actions/runs/53005841943) evidence.
The standalone Maven log reports 352 tests, 12 skipped, zero failures and zero errors.
An independent byte comparison of the consumer JAR with the Commons target JAR passed.

I inspected existing build evidence without rerunning Maven, Docker or hosted jobs.
Interactive IntelliJ use, full reactor verification and a hosted build of this unpublished revision remain unverified.
