## Context

[Step 2b](../archive/2026-12-21-extract-webcomponents-viewer/extraction.md) replaced the viewer directory with a Git submodule.
Causeway tracks the viewer commit, while the viewer records a compatible Causeway commit for standalone CI.
These references serve different builds and can advance independently.

## Goals / Non-Goals

Keep the two update queues independent and provide a repeatable way to test unreleased core changes.
Leave app repository edits to steps 4–7 and full release orchestration to steps 8–9.

## Decisions

### How the viewer gets core 4.0.0-SNAPSHOT

A viewer PR checks out the viewer and a separate copy of apache/causeway at the SHA in the viewer's `.github/framework-revision`.
The SHA selects source code.
The POM still declares `4.0.0-SNAPSHOT`, so the chosen source may include fixes made since the last release.

The viewer's `.github/verify.sh` first installs the supplemental model, then runs Maven install on core with tests skipped and the optional viewer disabled.
It validates and verifies the standalone viewer using the same fresh local Maven repository.
That directory contains the matching parent, BOM and framework artifacts even when no snapshots have been published.
Core never needs to fetch the viewer to bootstrap this build.

Run a separate check daily, on viewer main changes and on manual dispatch that resolves core main once and repeats the build in a different empty repository.
A failure there identifies compatibility work without invalidating the reproducible PR check.
Each successful check of a newer core commit opens or refreshes one viewer PR changing only `.github/framework-revision`.
The viewer requests auto-merge subject to required checks, reviews and ASF permissions.
Until that PR merges, the previous baseline remains in effect.
A successful viewer baseline update never advances the Causeway submodule pin.
A release-only baseline would delay access to those APIs and a moving PR baseline would make unrelated updates fail unpredictably.

### Route changes by the declaration being edited

Preserve the weekly root Maven and Actions entries on main, Maven labels and limit of 50 unless evidence identifies a gap.
Check actual update logs for optional-module resolution errors.
A version managed by a core BOM stays with core even if a viewer consumes it.
Viewer-owned POMs, npm trees and workflows belong to viewer maintainers.
Avoid recursive child builds in core update jobs and automated gitlink updates.

### Check hosted behaviour

Record default and target branches, version jobs, alert status and security PR status separately.
The commented settings in .asf.yaml do not establish live state.
Record inaccessible controls and the specific question for ASF administrators without assuming access or changing organisation policy.
Use a real viewer-only bot PR and core job evidence from the same period.
An empty PR list alone proves neither routing nor coverage.

### Bring changes into Causeway deliberately

Review one or more child updates together, select a reachable viewer SHA, update the gitlink and verify the combined profile against the proposed core tree.
Revert that pin change if integration fails after merge.
For each app, identify the default branch and v4 development line, inventory applicable ecosystems, verify hosted controls and test the app independently against explicitly versioned artifacts.

## Risks / Trade-offs

A viewer update may remain outside a framework release until a maintainer advances the pin.
Track pending security fixes during pin review.
If a scheduled update is unavailable, record routing as pending until an actual example is available.
