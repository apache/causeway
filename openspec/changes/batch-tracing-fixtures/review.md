# Independent review of batch-tracing-fixtures

I reviewed CAUSEWAY-4095 from `ad38964457b`, the parent of proposal `eb55ea49d7f`, through `3ef5ad21b46`.
I first reviewed `e75b76c912f` and then checked both fixes and the updated manual pack.
The scope included implementation commits `09e7dcc6872` and `67605770877`, the planned requirements, tasks and manual tests.
There were no local changes at the start of review.

## Regressions introduced by this change

I found no runtime regression in the existing scenarios.
Both low-priority findings from the first review are resolved.

### P3 Make the late-span test distinguish a timeout

At revision `e75b76c912f`, in `regressiontests/tracing-compatibility/src/test/java/org/apache/causeway/regressiontests/tracing/AgentSpanWindowTest.java:46-49`, the new test supplies a start marker and late span without a matching end marker.
Removing the late-span guard still lets the test pass because the missing end marker causes a timeout with the same exception type.

**Resolved** in `f82a2a04096`.
Lines 46–60 now supply the end marker and check distinct messages for a late span and an expired wait.
The updated MT-1 in `3ef5ad21b46` covers the distinction.

### P3 Correct the H2 isolation rationale

At revision `e75b76c912f`, in `openspec/changes/batch-tracing-fixtures/design.md:16`, the new design calls all H2 operations read-only.
The unchanged `regressiontests/tracing-compatibility/src/test/java/org/apache/causeway/regressiontests/tracing/AuditTrailTracingFixture.java:87-90` creates a table and inserts rows retained until JVM exit.

**Resolved** in `2bfd0a82d74`.
Lines 16–18 describe the retained audit rows and explain that the fixture neither reads earlier rows nor enforces uniqueness.
The design also describes processing the complete OTLP batch containing the end marker.

## Pre-existing defects

No pre-existing defects were identified in scope.

## Verification and open questions

I checked the Git diff and baseline ancestry, reviewed the worker protocol and fixture lifecycles, and compared the supplied logs and capture files.
The baseline and JDK 25, 26 and 27 runs had the same 56 scenarios including modes and sequence numbers.
Each batched run used four workers and passed the standard suite and three boundary tests.
The focused and isolated logs showed one scenario each.
The deliberate timeout identified the scenario, mode, startup stage and worker log.
Both closed captures contained the late child and external entry with matching manifest and span counts.
The optional batched evaluation also passed.

The coordinator reported three passing boundary tests after the fix and confirmed that disabling the late-span guard in a temporary copy now fails the targeted test.
I checked the updated assertions against the collector and verified the Git diff with `git diff --check ad38964457b 3ef5ad21b46`.
I did not rerun Maven or reproduce parallel CI load.
The evidence covers a startup timeout and does not independently exercise shutdown stalls.
No further requirement gaps were identified.
