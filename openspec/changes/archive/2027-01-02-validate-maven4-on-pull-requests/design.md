## Context

Commit `33122d9738c` added two declarations that already existed.
The main build failed while Maven read the reactor for the Mockito download, before tests ran.

## Goals / Non-Goals

Catch Maven 4 model errors in the existing Java check while retaining Maven 3 coverage.
Changes to application code, publishing, JavaScript checks and branch protection are outside this change.

## Decisions

Remove the two additions from the footer port and retain the existing managed version and test scope.
Use the same Maven 4 setup for both events.
After restoring the dependency cache, run `mvn -B -Dmodule-all validate` for pull requests and then select Maven 3.9.13 for the existing build.
The event determines the selection even if the contributor’s branch is named main.
A main push keeps Maven 4 for the full build.
A separate job would repeat checkout and Java setup and could require changing required checks.

## Risks / Trade-offs

Pull requests incur one extra Maven setup and validation phase.
Print both versions so a tool selection issue is visible in the log.
The validation phase checks project models and bound validation plugins, leaving full Maven 4 compilation and tests to main.
