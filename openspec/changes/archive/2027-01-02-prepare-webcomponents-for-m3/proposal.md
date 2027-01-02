## Why

[CAUSEWAY-4056](https://issues.apache.org/jira/browse/CAUSEWAY-4056) introduces two ways to use Causeway web components, but the BOM omits Vue and both viewer-specific SecMan integrations and the site’s Components menu hides both guides.
For 4.0.0-M3, application developers need a reliable path from discovering a viewer to running it with matching release artifacts.

## What Changes

- Manage all five viewer libraries in the Causeway BOM and verify the staged distribution with independent HTMX and Vue consumers.
- Document and test how to obtain the matching Vue frontend package separately from its Maven artifact.
- Add HTMX and Vue to Components and SecMan Spring Authentication to Extensions in causeway-antora and link the existing guides from the documentation home, Components landing page, deployment options, Maven guidance and M3 release notes.
- Integrate configuration and public Java API references and explain the supported scope compared with Wicket.
- Verify the assembled site with the pinned viewer and preserve core-only builds without dead links.
- Leave published bundle and actual M3 artifact verification to the [release follow-up](../../../planned-changes/web-component-viewer/m3-verification.md).

## Capabilities

### New Capabilities

- `webcomponents-distribution` covers dependency management, distribution and consumer verification.

### Modified Capabilities

- `webcomponents-repository-integration` adds discoverability and reference coverage to integrated documentation.

## Impact

Causeway owns the BOM, framework documentation and integration checks.
The viewer repository owns its guides and frontend package, causeway-antora owns the header and UI bundle, and causeway-workspace coordinates candidate verification.
No viewer runtime changes, feature parity work, screenshot collection, element catalogue or interactive workbench are planned.
