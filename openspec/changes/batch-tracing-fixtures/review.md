# Independent review of batch-tracing-fixtures

I reviewed CAUSEWAY-4095 from `ad38964457b`, the parent of proposal `eb55ea49d7f`, through `e75b76c912f`.
The scope included implementation commits `09e7dcc6872` and `67605770877`, the planned requirements, tasks and manual tests.
There were no local changes at the start of review.

## Regressions introduced by this change

I found no runtime regression in the existing scenarios.
I found two low-priority issues in the new test and design.

### P3 Make the late-span test distinguish a timeout

At `regressiontests/tracing-compatibility/src/test/java/org/apache/causeway/regressiontests/tracing/AgentSpanWindowTest.java:46-49`, the new test supplies a start marker and late span without a matching end marker.
Removing the late-span guard still lets the test pass because the missing end marker causes a timeout with the same exception type.
Supply an end marker and check the exception message identifies the late span.

### P3 Correct the H2 isolation rationale

At `openspec/changes/batch-tracing-fixtures/design.md:16`, the new design calls all H2 operations read-only.
The unchanged `regressiontests/tracing-compatibility/src/test/java/org/apache/causeway/regressiontests/tracing/AuditTrailTracingFixture.java:87-90` creates a table and inserts rows retained until JVM exit.
Describe why the current assertions remain independent when a worker retains rows.
Those statements neither read earlier rows nor enforce uniqueness.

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

I did not rerun Maven or reproduce parallel CI load.
The evidence covers a startup timeout and does not independently exercise shutdown stalls.
No further requirement gaps were identified.
