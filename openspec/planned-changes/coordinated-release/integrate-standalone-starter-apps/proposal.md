# Integrate HelloWorld and SimpleApp

[Coordinated release roadmap](../README.md) · Step 4 · Causeway, HelloWorld and SimpleApp

## Why

Cloning a starter replaces generating an application from an archetype.
The release workspace must preserve that experience.

## What Changes

- Pin both app repositories under apps/ and establish JPA-only v4 and v4-SNAPSHOT branches.
- Preserve historical major versions and update clone instructions and branch references.
- Keep HelloWorld a single Wicket application and preserve SimpleApp’s default Wicket launch.
- Use explicit framework parent versions with repository resolution and audit child POMs separately.
- Move staging and nightly repository configuration into build settings where feasible.
- Keep the public default branch on a usable release until its successor is available.

## Acceptance

Clone each stable starter outside Causeway with a fresh Maven repository, build and run it with documented commands and no special settings.
Verify development versions separately against locally installed framework snapshots.
