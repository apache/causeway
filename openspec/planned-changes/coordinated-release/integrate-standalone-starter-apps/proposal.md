# Integrate HelloWorld and SimpleApp

[CAUSEWAY-4087](https://issues.apache.org/jira/browse/CAUSEWAY-4087) · [Roadmap step 4](../README.md)

## Why

Developers clone these starters in place of generating applications from archetypes.
Causeway needs reproducible application sources for release testing while those same repositories must work independently.

## What Changes

- Pin published JPA development revisions as direct HTTPS submodules of `apache/causeway-workspace` at `repos/causeway-app-helloworld` and `repos/causeway-app-simpleapp`.
- Verify both as separate Maven consumers of installed framework snapshots and keep them outside the root reactor.
- Check that public starter clones run with released dependencies and no custom settings.
- Update contributor instructions and branch references while preserving the existing release candidate procedure.

## Capabilities

### New Capabilities

- `starter-app-integration` covers pin selection, build isolation and acceptance of standalone starter clones.

### Modified Capabilities

- `webcomponents-repository-integration` updates the guide expectation that currently describes all four apps as planned.

## Impact

The [HelloWorld proposal](https://github.com/apache/causeway-app-helloworld/blob/CAUSEWAY-4087-integrate-standalone-starter-apps/openspec/planned-changes/coordinated-release/integrate-standalone-starter-apps/proposal.md) and [SimpleApp proposal](https://github.com/apache/causeway-app-simpleapp/blob/CAUSEWAY-4087-integrate-standalone-starter-apps/openspec/planned-changes/coordinated-release/integrate-standalone-starter-apps/proposal.md) own their branches, POMs, launch behaviour, CI and dependency updates.
The workspace owns the application gitlinks, submodule configuration and cross-repository checks.
Core retains its viewer gitlink and contributor and release guidance.
Promote the starter integration requirements in the workspace and the guide requirement in core.
Shared orchestration and source packaging remain in steps 8 and 9.
