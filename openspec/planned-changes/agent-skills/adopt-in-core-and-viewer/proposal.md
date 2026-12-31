# Pilot adoption in core and viewer

[Agent skills roadmap](../README.md) · Step 3 · apache/causeway and apache/causeway-viewer-webcomponents

## Why

Core has existing skills and harness links while the viewer needs to work from a standalone clone.
These two checkouts exercise both migration and first installation.

## What changes

- Open a separate adoption PR in each repository using the same reviewed revision.
  Compare core's existing files before recording their ownership.
- Keep repository-specific build and test instructions in each local `AGENTS.md`.
  Preserve existing prompts, extensions, specs and archives.
- Test discovery through `.agents/skills/` in Codex and Pi with no global Causeway skills.
  Check for duplicates and remove legacy discovery links only after verifying the supported harnesses and local references.

## Acceptance

From ordinary fresh clones, confirm that both harnesses discover each shared skill once and can resolve the standards.
Exercise exploration and review on a disposable change using the appropriate repository's verification instructions.
Check discovery when working inside core's nested viewer checkout as well.
