# Extend SimpleApp and retire sample-html

[Coordinated release roadmap](../README.md) · Step 7 · SimpleApp, viewer-webcomponents and Causeway

## Why

SimpleApp can demonstrate viewer choice and replace the vanilla sample if its low-level acceptance coverage survives.

## What Changes

- Keep the existing Wicket build and startup commands as defaults without requiring frontend tools.
- Offer opt-in HTMX and Vue builds over the shared JPA domain with one viewer selected by default.
- Map sample-html tests and browser scenarios to SimpleApp or focused viewer tests, retaining plain HTML consumption of the packaged foundation module.
- Cover concurrent GraphQL initialisation, asset serving, authorised grids and menus, introspection and deterministic interactions.
- Reconcile explicit sample-html routes and requirements in graphql-web-component-context, generic-htmx-web-component-viewer and domain-web-components.
- Remove the old module, scripts and references after replacement coverage passes.

## Acceptance

Build and run each viewer from a standalone clone.
Trace every retired acceptance scenario to a passing replacement or an explicitly agreed change in behaviour.
