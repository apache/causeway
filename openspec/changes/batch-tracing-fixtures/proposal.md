## Why

CAUSEWAY-4095 addresses 56 child JVM launches in the standard tracing compatibility run.
A fixture on PR #4025 timed out after 120 seconds under parallel CI load and passed on retry.

## What Changes

- Reuse bounded child JVMs while retaining real Java agent instrumentation, Spring application lifecycles and individual assertions.
- Separate scenario telemetry and expose progress, timings and bounded failure diagnostics.
- Keep process isolation for offline captures.

## Capabilities

### New Capabilities

- `tracing-fixture-execution` covers scenario execution, telemetry isolation and diagnostics.

### Modified Capabilities

None.

## Impact

Only test infrastructure in `regressiontests/tracing-compatibility` changes.
The production tracing bridge, JDK 28 exclusion and CI configuration remain unchanged.
