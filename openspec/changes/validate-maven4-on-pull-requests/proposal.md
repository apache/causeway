## Why

[CAUSEWAY-4097](https://issues.apache.org/jira/browse/CAUSEWAY-4097) addresses the [broken Java build](https://github.com/apache/causeway/actions/runs/53264913024) following the Wicket footer port.
Maven 3 warned about duplicate Wicket tester dependencies on the pull request, then Maven 4 rejected them on main.

## What Changes

- Keep a single managed Wicket tester declaration and one test dependency in the Wicket UI test module.
- Validate the reactor with the main build’s Maven 4 version on pull requests targeting main.
- Keep full Maven 3 builds on pull requests and full Maven 4 builds on main.

## Capabilities

### New Capabilities

- `maven-reactor-validation` covers cross-version reactor validation and the CI build selection.

### Modified Capabilities

None.

## Impact

The changes affect the framework BOM, Wicket UI test POM and Java leg of the verification workflow.
The managed version, test scope and Wicket runtime behaviour stay unchanged.
