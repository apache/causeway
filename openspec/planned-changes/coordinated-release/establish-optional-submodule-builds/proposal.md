# Establish optional submodule builds

[Coordinated release roadmap](../README.md) · Step 1 · Causeway

## Why

Core contributors need a working default build without fetching viewer or application sources.

## What Changes

- Define five direct Git submodule paths, public clone URLs and a procedure to initialise only selected repositories at pinned commits.
- Document how to switch a detached checkout to a development branch and submit an updated pin.
- Add an opt-in viewer profile to the root POM when the viewer path is ready, preserving the existing default reactor.
- Support an ignored local marker and explicit profile selection without adding the viewer twice.
- Reserve app markers for second-stage orchestration and keep apps outside the framework reactor.
- Document interaction with module-all, CI and clean checkouts.

## Acceptance

Compare reactor membership for a plain clone, an initialised but disabled checkout, marker activation and explicit activation.
A requested but missing checkout must produce an actionable failure.
