# Testing CAUSEWAY-4095

Run from the repository root with Maven, a JDK from 25 to 27 and permission to bind loopback ports.
The tracing compatibility module supplies its own HTTP collectors, in-memory databases and Quartz scheduler.
The commands below use a shell function to select the module and its prerequisites.

```sh
verify_tracing_fixtures() {
    mvn -Dmodule-regressiontests -pl regressiontests/tracing-compatibility -am \
        -Dmaven.compiler.proc=full -Dsurefire.failIfNoSpecifiedTests=false "$@" test
}
```

Worker logs remain under `regressiontests/tracing-compatibility/target` until the module is cleaned.
Use a new temporary directory for each offline capture and discard it after inspection.

## MT-1 Bounded compatibility suite and scenario isolation

**Given** a clean test invocation with duration evaluation and capture unset.

**When** running the following checks for each JDK after updating `JAVA_HOME`.

```sh
mvn --version
verify_tracing_fixtures -Dtest=MicrometerTracingCompatibilityTest,AgentSpanWindowTest
```

**Then** expect 56 scenario completions with elapsed times and four worker PIDs covering boot, agent, inactive and none.
The 21 standard JUnit methods pass with only duration evaluation skipped.
All three boundary tests pass, including the duplicate spans grouped after their end marker, late telemetry and a missing marker.
The late-span test supplies a complete batch and checks the late-span diagnostic independently of the timeout assertion in `f82a2a04096`.
This checks the switch to worker reuse in `67605770877` while preserving the existing JDBC, HTTP, Quartz and application assertions.

Result:

## MT-2 Focused execution and cleanup

**Given** no capture directory.

**When** selecting only the agent and JDBC test.

```sh
verify_tracing_fixtures '-Dtest=MicrometerTracingCompatibilityTest#agentJoinsFrameworkAndJdbcWithoutDuplicateSpans'
```

**Then** expect one worker in agent mode and one successful scenario.
Check that the logged PID has exited with `ps -p PID`.

Result:

## MT-3 Scenario isolation during offline capture

**Given** an empty capture directory.

**When** selecting the optional duration evaluation.

```sh
capture=$(mktemp -d)
verify_tracing_fixtures '-Dtest=MicrometerTracingCompatibilityTest#durationEvaluationCapturesLateChildAndExternalParentInBothOwners' \
    -Dcauseway.tracing.evaluation=true -Dcauseway.tracing.evaluation.capture-dir="$capture"
ls "$capture"
```

**Then** expect two closed JSON captures, one for boot and one for agent, and no reusable worker log line.
Check that each span list includes `duration.evaluation.late-error` and `duration.evaluation.remote-entry`.
Check that the manifest length matches the span count and the closure description records process exit.

Result:

## MT-4 Bounded waits and diagnostics

**Given** a deliberately short worker timeout.

**When** launching the agent test with that timeout.

```sh
verify_tracing_fixtures '-Dtest=MicrometerTracingCompatibilityTest#agentJoinsFrameworkAndJdbcWithoutDuplicateSpans' \
    -Dcauseway.tracing.timeout-seconds=1
```

**Then** expect an intentional test failure identifying the test, agent mode, timeout stage and log path.
Check the PID has exited and repeat MT-2 with the normal timeout.

Result:

## MT-5 Isolated comparison and optional evaluation

**Given** no capture directory.

**When** running one explicit comparison followed by a batched evaluation.

```sh
verify_tracing_fixtures '-Dtest=MicrometerTracingCompatibilityTest#agentJoinsFrameworkAndJdbcWithoutDuplicateSpans' \
    -Dcauseway.tracing.isolated=true
verify_tracing_fixtures '-Dtest=MicrometerTracingCompatibilityTest#durationEvaluationCapturesLateChildAndExternalParentInBothOwners' \
    -Dcauseway.tracing.evaluation=true
```

**Then** expect the first run to pass without a reusable worker and the second to pass with boot and agent workers.
The evaluation still checks external parentage and late child timing.

Result:
