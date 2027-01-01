## Context

The observation bridge delegates to either the attached agent or Spring Boot.
Each test currently starts its own JVM and waits for process exit to drain telemetry.

## Goals / Non-Goals

Keep existing JUnit methods, real HTTP, JDBC and Quartz paths and all assertion bodies.
Defer context reuse, simulated instrumentation and JDK 28 compatibility.

## Decisions

Run scenarios serially in a lazily started worker per mode for the test class.
The four modes separate agent installation and Spring profiles while bounding concurrent memory use.
Invoke the original fixture entry points with fresh arguments, contexts and server lifecycles.
The Quartz fixture runs once per mode.
The audit fixture reuses its in-memory H2 table within a worker and inserts rows without reading them or enforcing uniqueness.
OTLP groups spans by instrumentation scope, so the collector consumes the whole batch containing the end marker.

Use private process streams for commands and acknowledgements.
Use fresh endpoints for Boot exports and metrics.
For each agent worker use the real OTLP exporter and unique boundary spans in its ordered stream to delimit completed scenarios.
Wait for the end boundary after context closure before using results.
Keep the process-per-scenario path for capture files whose contract includes process exit, and as a comparison mode.

## Risks / Trade-offs

Agent delivery is asynchronous, so a fixed delay cannot establish completion.
Reject missing boundaries, isolate late exports and retire failed workers.
Bound startup, scenario execution, export and shutdown waits, and retain diagnostic output.
The worker limit applies to a successful standard run.
