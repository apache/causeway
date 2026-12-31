# Independent review of move-build-logic-into-image

Core baseline `047f03d5518` contains the proposal on `b0cc277f890`.
Reviewed core through `f4363af7768`, refreshed through `f06e1848475`, and `apache/causeway-build-image` from `065cf34` through `d45ecd7` (v1.3.0).
Both worktrees were clean at review start.
Only this untracked review report was present during the refresh.
Scope includes the launcher's source transport, image commands, viewer expectations, tests, documentation and seven manual scenarios.

## Regressions introduced by this change

No open regressions.

### P2 — Preserve Docker exit codes during probing and staging (resolved)

At `f4363af7768`, core `build.sh:80–82` and `build.sh:92–95` invoke `die` on a failed container command, replacing the actual status with 1.
At baseline, an unavailable image returned Docker status 125 as required by `scripts/ci/test-container-build.py:160–164`.
The adopted launcher in `10feba24198` returns 1 for that case and also converts a staging failure of 42 to 1.
The original harness asserted those conversions in `scripts/local/test-build-image.sh:75,91`.
This prevents callers from distinguishing Docker failures from ordinary build failures and conflicts with `openspec/changes/move-build-logic-into-image/specs/image-build-commands/spec.md:50–53`.

**Disposition** — Fixed in `a26585c06d1`.
The launcher passes the failing status to `die` before printing the diagnostic.
The incompatible interface comparison still returns 1.
The refreshed harness verifies 125 and 42 and checks that neither failure starts Maven.
Manual scenario MT-2 now records both statuses in `f06e1848475`.

## Pre-existing defects

No findings.

## Verification and open questions

I reran the launcher and workflow harnesses after the fix and both passed, including the corrected exit code assertions.
The coordinator separately confirmed exit 125 with real Docker for a missing local image ID.
Strict OpenSpec validation and whitespace checks on both implementation ranges passed.
I compared staging, bootstrap, scope selection and test evidence against the prior core helpers and inspected the image smoke fixtures.
I relied on the recorded native architecture publication, anonymous pulls, four full clean builds and rollback in `openspec/changes/move-build-logic-into-image/manual-tests.md:127–136` without repeating those long-running checks.
No further requirement gaps identified.
