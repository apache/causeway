# Prepare releases in the build container

[Coordinated release roadmap](../README.md) · Step 8b · causeway-workspace and causeway-build-image

## Why

Release managers need a tested environment for signing and staging without making private credentials a prerequisite for building or reviewing a candidate.

## What Changes

- Extend the step 3c image with the release tools required by the step 9 procedure, including GPG and SVN.
- Package release commands and templates in the image and reuse the two-stage verification from step 8.
- Keep non-secret candidate configuration and the reviewed image digest in the workspace.
- Separate preparation, signing, staging and publication with explicit approval before external writes.
- Give release managers an explicit release mode with a fresh Maven repository and a dedicated runtime mount for only the credentials needed by each operation.
- Mount the selected Maven settings file read-only at runtime and pass its container path through Maven `-s`.
  Support a minimal release file or explicitly selected `~/.m2/settings.xml` and any necessary decryption material separately.
  Keep the host Maven cache separate and isolate signing material.
  Record only non-sensitive outcomes in the [release checklist](../track-release-progress/proposal.md).
- Use read-only inputs where possible and disposable writable state for tools that need it.
- Keep credentials out of image layers, build arguments, source trees, caches, logs and candidate outputs.
- Keep ordinary builds, PR jobs and candidate verification independent of signing and publication access.

## Acceptance

Rehearse preparation with disposable credentials and an isolated staging target.
Verify that missing credentials stop publication before any external change and that a failed run leaves no secrets in retained outputs.
Have a second user verify the extracted candidate with the same pinned image and no private credentials.
Leave the real publication sequence, vote and retry procedure to step 9.
