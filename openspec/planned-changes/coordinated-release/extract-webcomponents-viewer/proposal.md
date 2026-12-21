# Extract viewer-webcomponents with history

[Coordinated release roadmap](../README.md) · Step 2 · Causeway and viewer-webcomponents

## Why

Viewer maintainers need an independent repository while the viewer remains a framework deliverable.

## What Changes

- Extract the history of viewers/webcomponents into apache/causeway-viewer-webcomponents, investigating earlier paths and retaining authorship and commit history.
- Record the source revision and old-to-new commit mapping and compare the extracted tree before adapting it.
- Preserve Causeway history and replace the directory with a pinned submodule only after its commit is available upstream.
- Keep the existing Maven coordinates and support both the framework reactor and a standalone build against installed framework dependencies.
- Resolve the GraphQL incompatibility noted in the root POM and audit parent paths, scripts, BOM coverage and frontend assets.
- Move viewer-specific specs and plans with traceable archive references, leaving GraphQL contracts in core.
- Retain the embedded samples until their replacements pass.

## Acceptance

Trace representative files through history and reproduce both builds from clean checkouts.
Verify that core builds with the viewer absent and that the pinned checkout matches the intended source.
