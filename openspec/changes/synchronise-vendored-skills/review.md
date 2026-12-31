# Independent review of synchronise-vendored-skills

I reviewed core from `8a7fa7f16ee` through `713eab9f2d4`, including the proposal in `c4724246431`, and apache/causeway-agent-skills from `7c377dc` through `2926f7b`.
Both worktrees were clean at the start of the review.
The scope includes the shell entry point, Python implementation, maintainer instructions, integration tests and five manual scenarios.

## Regressions introduced by this change

No findings.

## Pre-existing defects

No findings.

## Verification and open questions

The source and target checks in `scripts/sync.py:71–123` select committed inputs independently of the source working tree.
The inventory and lock checks in `scripts/sync.py:131–166` derive ownership from the recorded source revision before planning any writes.
I checked local conflicts, optional link handling and write recovery in `scripts/sync.py:169–313` against the consumer ownership requirements.
All ten disposable integration tests passed with `python3 -B tests/test_sync.py -v`, including a simulated lock write failure, an unmerged path, unavailable history, rollback and an independent clone.
Strict change validation and Git whitespace checks passed for the reviewed ranges.
No in-scope requirement gaps were identified.
I did not test concurrent writers, interruption by process termination, other operating systems or the oldest documented tool versions.
Real consumer adoption and live harness discovery remain for the step 3 pilot.
