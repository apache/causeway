# Integrate ReferenceApp

[Coordinated release roadmap](../README.md) · Step 6 · ReferenceApp and workspace

## Why

The reference application should expose framework capabilities across viewers and participate in every release.

## What Changes

- Reconcile the latest upstream modules and version settings before migrating the local checkout.
- Use explicit versions in place of the existing revision expression and verify framework BOM resolution.
- Pin the JPA application at `repos/causeway-app-referenceapp` in the workspace and retain its Wicket coverage.
- Provide side-by-side Wicket, HTMX and Vue views over shared data.
- Move app-specific specifications and comparison scenarios into ReferenceApp and document viewer capability gaps.

## Acceptance

Run representative property, collection and action scenarios across all three viewers from one shared fixture.
Verify an independent build against the intended framework version.
