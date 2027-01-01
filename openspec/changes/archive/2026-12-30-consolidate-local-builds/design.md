## Context

[Step 3c](https://github.com/apache/causeway-workspace/blob/main/openspec/changes/archive/2026-12-30-establish-containerised-build-environment/design.md) verifies committed trees with a pinned image and fresh Maven repository.
CAUSEWAY-3892 moved the previous root script to `retired/scripts/build.sh` unchanged in `a61a6dd707a`.
It combined Maven goals with Git cleanup, pulls, offline flags, telemetry and interactive log handling.
Only installation and clear goal selection belong in this change.

## Goals / Non-Goals

Make edited snapshots available to a local Maven consumer without rebuilding the host toolchain.
Keep native IDE builds, explicit clean verification and existing CI independent.
Leave publishing, deployment, site builds and cache management by CI out of scope.

## Decisions

- Reuse the root launcher's image checks, explicit scope, logging and disposable source workspace.
  Share the supplemental model, agent bootstrap and reactor checks in the local container runner.
  Install with `-DskipTests` for development speed and keep full checks in `verify`.
- Stream current contents of Git-indexed paths with Python 3.
  Ignore untracked files, deleted paths, other gitlinks, build caches and the activation marker.
  A bind mount of the whole checkout would expose local settings and mutate generated files.
- Select the current viewer working tree only on request and report its actual revision.
  This enables work across branches while verification continues to require the pinned commit.
- Mount only `.build/maven-repository` for installation and run with the host UID and GID.
  A named Docker volume would make native downstream Maven use harder.
  The repository belongs to this checkout and remains disposable.

## Risks / Trade-offs

Only build trusted edits because installation can modify cached dependencies.
After interrupted builds or branch changes a stale snapshot can remain available.
Document a cache reset and avoid concurrent writes.
Keep a disposable home even during development and record the selected scope, paths and failing phase.
