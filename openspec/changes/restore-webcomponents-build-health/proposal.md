# Restore viewer-webcomponents build health

[CAUSEWAY-4087](https://issues.apache.org/jira/browse/CAUSEWAY-4087) · [Coordinated release roadmap](../../planned-changes/coordinated-release/README.md) · Step 2a

## Why

[Step 1](../archive/2026-12-21-establish-optional-submodule-builds/review.md) exposed an HTMX Petclinic test compilation failure and a separate Vue Petclinic validation failure.
A passing build in the existing repository lets maintainers distinguish compatibility defects from regressions introduced by extraction.

## What Changes

- Reproduce both failures from a clean checkout and fix them in the existing viewer tree.
- Verify current GraphQL behaviour, frontend assets, embedded samples and viewer browser acceptance.
- Document repeatable checks and capture their results against an identifiable source revision.
- Merge the fixes independently before [step 2b](../../planned-changes/coordinated-release/extract-webcomponents-viewer/proposal.md) begins.

## Capabilities

### New Capabilities

- `webcomponents-build-baseline` defines the executable checks and comparison evidence required before moving viewer sources.

### Modified Capabilities

None.
Existing viewer and GraphQL behaviour remains the acceptance contract.

## Impact

Scope includes viewer POMs, tests, required compatibility fixes, verification tooling and build documentation.
Keep the default core reactor unchanged.
No history filtering, submodule creation, repository migration or specification transfer occurs in this change.
