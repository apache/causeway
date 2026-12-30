## Context

The [viewer baseline](../archive/2026-12-21-restore-webcomponents-build-health/verification.md) recorded a working JDK 21, Maven 3.9.13, Node 26, npm 11 and headless Chromium combination.
The root reactor selects the viewer with a profile or an ignored marker.
A clean verification must also install the supplemental model from source.
The [proposal](proposal.md) adds a controlled environment for reproducing these checks while the existing CI matrix continues to exercise other toolchains.

## Goals / Non-Goals

A contributor with Git and Docker can verify a committed revision with an empty Maven repository and public dependency access.
The same image must handle both scopes.
Reproducibility here means repeatable inputs and observable outcomes, without a guarantee of identical binaries or offline dependency resolution.

Application builds, warm developer caches, signing, deployment and integration CI scheduling belong to later work.
The normal native workflow remains available for uncommitted edits.

## Decisions

### Keep tooling independent of the release

Maintain the Dockerfile, base digest, tool versions, smoke tests, licences and update configuration in `apache/causeway-build-image`.
Start with the recorded baseline and check browser compatibility against the pinned viewer during implementation.
Include Git, Bash, Python and required Linux libraries alongside the JVM and frontend tools.
Use Temurin 21 as the runtime base and let the viewer Maven profiles own the Playwright version.
The image supplies headless Chromium libraries and fonts while the sample test scripts download the matching browser on demand.
Image CI checks the libraries offline and viewer acceptance tests exercise the real browser.
Neither ordinary verification scope invokes the optional browser profiles.
Document the supported platform and exact versions for each published image.
Image CI builds and tests changes without publication credentials on PRs.
Use a reviewed versioned publication and record the immutable image reference in core.
An image update gets a separate core pin review so changing a tag cannot change an existing verification run.

Embedding the build logic in the image would couple every reactor change to image publication.
Instead core supplies the commands and keeps the image outside the six release trees.
The image repository can be bootstrapped independently while the first core integration is tested with a local image ID.
Acceptance requires a published digest that another contributor can pull.

### Select inputs before starting Docker

| Command in core | Inputs | Root Maven selection |
|---|---|---|
| `./build.sh verify` | Committed core tree | Default reactor |
| `./build.sh verify --viewer` | Same core tree plus its recorded viewer commit | `-Pviewer-webcomponents` |

Resolve core HEAD once and report that local edits are excluded.
Export tracked sources into a disposable workspace, omitting Git metadata, ignored markers, host build output and unrelated submodules.
For combined verification read the gitlink from that core revision and require an initialised viewer checkout at that commit.
Check the submodule root explicitly because Git can resolve an empty submodule directory to the parent repository.
Give the expected and actual revision and the pinned checkout instructions on failure.
Never fetch, reset or advance the viewer implicitly.
Core-only verification must work even when the viewer directory is absent or at a different revision.

### Isolate each run

Use a fresh writable source copy, non-root process, disposable home and empty Maven repository per invocation.
Avoid bind-mounting the developer checkout directly because Maven writes generated files and local markers affect selection.
Pass only the staged inputs and explicit output location.
Keep host settings, credential directories and the Docker socket outside the container.
Allow public dependency downloads and retain the build log and test summaries after cleanup.

Install `supplemental-model/pom.xml` with Maven first.
Run root `validate` and `clean verify` with the same scope and isolated `maven.repo.local` for that invocation.
Check reactor membership and the viewer test summaries against the selected scope.
Record the image digest, platform, tool versions, core SHA, optional viewer SHA and results.
Return a failing status for any failed phase, identifying the phase even when output is piped to a log.

## Risks / Trade-offs

- Fresh downloads increase runtime and expose network failures.
  Distinguish resolution failures from failed tests and keep this optional for core contributors.
- Browser binaries vary by platform.
  Smoke-test a headless launch and document tested architectures and any emulation requirement.
- Exporting committed files can omit generated inputs.
  Exercise both paths in fresh clones and generate prerequisites inside the container.

## Migration Plan

Build and test the image first, then publish a version and verify the pinned digest from a separate checkout.
Add the launcher and instructions in core with evidence from both clean runs.
If a new image regresses, revert the pin to the previous tested digest.
For the first adoption, contributors can continue running the native Maven commands.

## Publication and platform decisions

The intended Docker Hub destination is `docker.io/apache/causeway-build-image`.
The image repository records this destination in the `BUILD_IMAGE` Actions variable.
Publish the reviewed Linux amd64 and arm64 images together and pin the combined digest in core after checking public access.
The temporary `BUILD_IMAGE_OVERRIDE` secret directed version 1.1.0 to `docker.io/danhaywood/apache-causeway-build-image`.
Both native smoke checks passed for that release.
Switch to the Apache namespace through a new reviewed publication and a separate digest update in core.
