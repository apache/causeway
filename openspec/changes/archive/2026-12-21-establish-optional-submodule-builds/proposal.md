# Establish optional submodule builds

[CAUSEWAY-4087](https://issues.apache.org/jira/browse/CAUSEWAY-4087) · [Coordinated release roadmap, step 1](../../../planned-changes/coordinated-release/README.md)

## Why

Core contributors need a predictable default Maven build even when the webcomponents viewer is absent or temporarily incompatible with GraphQL.
Viewer contributors need to opt into the same reactor locally and in CI before the viewer moves to its own repository.

## What Changes

- Define five direct submodule locations, public clone URLs and a contributor workflow for pinned checkouts and pin updates.
- Select the existing viewer directory once via an explicit Maven profile or ignored local marker.
- Preserve ordinary and module-all builds when the viewer is unselected, even with all sources present.
- Explain how to recover when the selected viewer is missing.
- Reserve app markers for later orchestration and keep all apps outside the framework reactor.

## Capabilities

### New Capabilities

- `optional-submodule-builds` governs checkout conventions, opt-in viewer aggregation and core build isolation.

### Modified Capabilities

None.

## Impact

The implementation affects the root POM, ignore rules, build checks and contributor documentation.
It introduces no Git links, remote repository writes, application builds or release changes.
Step 2 owns viewer extraction, history preservation and GraphQL compatibility repairs.
