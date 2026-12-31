# Modernise Petclinic v4 and move viewer samples

[Coordinated release roadmap](../README.md) · Step 5 · Workspace, Petclinic, viewer-webcomponents and Causeway

## Why

The existing v4 checkout still uses SimpleApp coordinates while the viewer maintains a separate deterministic Petclinic port.

## What Changes

- Establish distinct Petclinic coordinates and a working JPA domain and fixture set on the v4 development line.
- Use the embedded port and its PROVENANCE.adoc to preserve attribution, stable identifiers, data and routes.
- Move the shared domain and HTMX and Vue applications into Petclinic alongside Wicket.
- Support simultaneous viewers over the same domain and test secured and ordinary interactions.
- Pin `repos/causeway-app-petclinic` in the workspace, move application specifications and tests, then retire the three embedded Petclinic modules and their build references.
- Leave tutorial tag cleanup to separate work.

## Acceptance

Exercise equivalent owner, pet and visit scenarios through each viewer and verify side-by-side operation.
Build the viewer independently without Petclinic and run the app against installed artifacts.
