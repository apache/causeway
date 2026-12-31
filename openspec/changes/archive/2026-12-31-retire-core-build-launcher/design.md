## Context

The archived 3d, 3e and 3f changes introduced local installation, parallel CI and the image interface.
The [workspace implementation](https://github.com/apache/causeway-workspace/tree/034aa9d3bde2b630ace25fc4f6a28221066c6cbc) now owns the digest, source archives, verification and independent manual and scheduled jobs.
Its launcher and workflow tests exercise failed viewer input and independent core outcomes.
All four actual builds passed in the linked run.

## Goals / Non-Goals

Make a standalone core clone sufficient for editing and installing snapshots.
Keep the existing primary pipelines, reactor semantics, image commands and release procedures unchanged.

## Decisions

Remove the experimental workflow and its private test together with the root launcher, lock and launcher test.
Keep the old cache ignored to avoid exposing user files.
Preserve scripts/ci/viewer-tests.list because the image reads it from the selected core archive.
Use native Maven bootstrap, verify and install with the same repository as downstream consumers.
Document workspace replay using the full core SHA on GitHub.
Point the build-image README to workspace verification and its own offline smoke checks.

## Risks / Trade-offs

Native Maven sees working files and user settings.
An old isolated installation does not populate the native repository.
Remind developers to reinstall snapshots and select the viewer explicitly when needed.
Compare CI files against the parent and run native checks in a disposable standalone clone.
