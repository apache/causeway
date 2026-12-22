# Separate dependency updates and CI

[CAUSEWAY-4087](https://issues.apache.org/jira/browse/CAUSEWAY-4087) · [Roadmap step 3](../../../planned-changes/coordinated-release/README.md) · [Viewer proposal](https://github.com/apache/causeway-viewer-webcomponents/blob/d718acd8cb2cddde3cb922ef00bc184357dcd1aa/openspec/changes/archive/2026-12-22-separate-dependency-update-streams/proposal.md)

## Why

Core and viewer maintainers need independent Dependabot queues after extraction.
Viewer contributors also need to test unreleased framework changes before the next Causeway release.

## What Changes

- Preserve Causeway Maven and GitHub Actions coverage and verify viewer-only changes arrive in the viewer repository.
- Document who owns versions inherited from core and how maintainers bring reviewed viewer changes into the combined build.
- Keep the viewer PR baseline on a compatible core source commit that builds 4.0.0-SNAPSHOT locally and advance it through one auto-merge PR after successful checks against core main.
- Keep Causeway’s viewer submodule pin under explicit maintainer control.
- Verify scheduled updates, security alerts and security PR settings independently for both repositories.
- Provide an onboarding checklist for HelloWorld, SimpleApp, Petclinic and ReferenceApp as they join.

## Capabilities

### New Capabilities

- `dependency-update-ownership` defines repository boundaries, evidence for update routing and deliberate integration.

### Modified Capabilities

None.
The [existing integration contract](../../../specs/webcomponents-repository-integration/spec.md) already supports standalone CI against an identified framework revision.

## Impact

Causeway owns core configuration, cross-repository guidance and integration evidence.
The companion change owns viewer configuration and CI.
Application changes remain with their onboarding steps and coordinated release automation remains in steps 8 and 9.
