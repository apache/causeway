# Extract viewer-webcomponents with history

[CAUSEWAY-4087](https://issues.apache.org/jira/browse/CAUSEWAY-4087) · [Coordinated release roadmap](../README.md) · Step 2b · Causeway and viewer-webcomponents

## Why

Viewer maintainers need an independent repository while the viewer remains a framework deliverable.

## What Changes

- Extract the history of viewers/webcomponents into apache/causeway-viewer-webcomponents, investigating earlier paths and retaining authorship and commit history.
- Record the source revision and old-to-new commit mapping and compare the extracted tree before adapting it.
- Preserve Causeway history and replace the directory with a pinned submodule only after its commit is available upstream.
- Keep the existing Maven coordinates and support both the framework reactor and a standalone build against installed framework dependencies.
- Check compatibility with the current GraphQL API and audit parent paths, scripts, BOM coverage and frontend assets.
- Move viewer-specific specs and plans with traceable archive references, leaving GraphQL contracts in core.
- Retain the embedded samples until their replacements pass.

## Prerequisite

Step 2a must be merged separately and its passing verification suite reproduced at the exact source revision before filtering any history.
Keep compatibility repairs out of the extraction.
Compare module, test and asset results after standalone extraction and again after parent integration.

## Capabilities

### New Capabilities

- `webcomponents-repository-integration` covers history preservation, pinned integration, independent builds and ownership of viewer specifications.

### Modified Capabilities

- `generic-htmx-web-component-viewer` transfers the outdated full-project reactor requirement to the framework integration contract while preserving application opt-in.

## Impact

**BREAKING** for contributors who expect the viewer sources in a plain Causeway clone after cutover.
Initialise the viewer submodule to populate the same path.
Update Antora inputs, contributor instructions, test launchers and repository-relative references.
Keep the existing optional-submodule-builds profile contract and Maven coordinates.
Independent Dependabot configuration, app migrations and coordinated releases remain later steps.

## Acceptance

Trace representative files through history and reproduce both builds from clean checkouts.
Verify that core builds with the viewer absent and that the pinned checkout matches the intended source.
