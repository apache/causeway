# Coordinate releases and verify the source distribution

[Coordinated release roadmap](../README.md) · Step 9 · All six repositories

## Why

Release managers need a repeatable way to release the framework, viewer and four apps together without exposing unfinished candidates to starter users.

## What Changes

- Extend the release guide and verification script with a resumable preparation procedure recording starting revisions, candidate commits and pins.
- Update explicit project, parent, BOM and dependency versions in each repository and verify effective versions.
- Prepare child commits on release work branches before recording the five pins in Causeway.
- Assemble the signed source archive from exactly those sources, checking licences, notices, generated outputs and absent or dirty submodules.
- Stage framework and viewer artifacts and verify apps against staged artifacts separately from the source build.
- Keep app deployment disabled unless separately agreed.
- After approval and artifact availability, tag the corresponding commits, advance stable app branches and reset development versions and pins.
- Document retry and abandoned candidate handling without moving approved tags.

## Acceptance

Rehearse a failed candidate and retry.
Extract the archive outside Git, run both build stages and test all four apps.
Verify the released starter commits work unchanged using public artifacts before advancing the advertised branches.
