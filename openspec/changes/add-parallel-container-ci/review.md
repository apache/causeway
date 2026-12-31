# Independent review of add-parallel-container-ci

Baseline `fb38c940224` through reviewed revision `dc3697dc5a3`.
The working tree was clean before review.
Scope includes the standalone workflow, offline harness, contributor instructions and OpenSpec change.

## Regressions introduced by this change

No findings.
The existing workflows and their supporting scripts are unchanged.
The new workflow at `.github/workflows/ci-container-verify.yml:21-60` limits execution to dispatch and schedule on the default branch, checks out the event SHA and disables matrix fail-fast.
Only the combined job initialises the viewer.

## Pre-existing defects

No findings in the reviewed paths.

## Verification and open questions

No implementation gaps identified.
Strict OpenSpec validation, Git whitespace checks and Bash syntax checks passed.
I ran `scripts/local/test-container-workflow.sh:20-71` and confirmed core success, viewer exit 42 and submodule exit 17.
The harness exercises the shell steps with test doubles.
It does not exercise GitHub job scheduling or the artifact service.
I checked reporting and artifact retention in `.github/workflows/ci-container-verify.yml:62-95` and the comparison instructions in `antora/components/conguide/modules/ROOT/pages/building-apache-causeway.adoc:274-309`.

I inspected the local ARM64 logs at `295bd30a981` referenced in `openspec/changes/add-parallel-container-ci/manual-tests.md:59-72`.
Both used the same digest and succeeded with 165 and 176 modules respectively.
The combined run confirmed the pinned viewer, both Node suites and eight Java test modules.
I did not repeat the Docker builds.

Hosted acceptance remains open in `openspec/changes/add-parallel-container-ci/tasks.md:10`.
After the workflow reaches the default branch, record one manual and one scheduled run, check the artifacts and ordinary PR behavior, and compare the corresponding revisions as described in MT-2 and MT-3 before archive.

## Independent archive review — 2026-12-31

Baseline `fb38c940224` through `7324a7a43c5`.
Since the original review at `dc3697dc5a3`, only the review, manual evidence and task disposition changed.
No regressions, pre-existing defects or new implementation gaps were found.

I checked the manual dispatch evidence in [manual-tests.md](manual-tests.md) lines 74–96 against the viewer gitlink and image lock at `d4ffb17367b`.
Both pins matched.
The record covers both hosted scopes, downloaded artifacts, matching local runs and the existing main build at that revision.
I reran strict OpenSpec validation, Git whitespace checks and the offline workflow harness successfully.
I did not repeat the hosted run or Docker comparisons.

The maintainer explicitly approved archiving with task 2.2 unchecked in [tasks.md](tasks.md) lines 10–16.
The scheduled event, its artifact retrieval and its same-revision comparison remain unverified.
This supersedes the earlier recommendation to wait for both events before archive.
