## Context

[Step 3c](../archive/2026-12-30-establish-containerised-build-environment/design.md) kept commands in core to avoid an image release for every reactor edit.
[Step 3d](../archive/2026-12-30-consolidate-local-builds/design.md) added development installation.
[Step 3e](../archive/2026-12-31-add-parallel-container-ci/design.md) uses the same verification interface in Actions.
The upcoming release workspace makes shared procedures worth versioning independently.
Keep project structure, dependency versions and reactor definitions in the source repositories.

## Goals / Non-Goals

One image implements the build procedure for both developer and future release workspaces.
A plain core checkout needs only Git, Bash and Docker for the four launcher commands.
Keep source repositories on the host and generated build files in disposable containers.
Defer workspace initialisation, application selection, publishing and credentials to their roadmap steps.

## Decisions

### Supply an explicit image command

Install a named executable in the image, for example `causeway-build`, with a versioned interface and help.
Keep ordinary shell commands available for existing smoke tests and image users.
Expose a cheap, offline interface check before staging sources.
Pass arguments as separate values and reject unsupported versions, actions and scopes with actionable errors.

| Host invocation | Source selection | Container operation |
|---|---|---|
| `./build.sh verify` | Committed core only | Fresh clean verification |
| `./build.sh verify --viewer` | Committed core and its exact viewer gitlink | Fresh clean verification and viewer test checks |
| `./build.sh install` | Indexed core paths with working-tree contents | Cached installation with Java tests skipped |
| `./build.sh install --viewer` | Indexed paths in both current checkouts | Cached installation with explicit viewer profile |

Keep the host shim responsible for finding core, reading the committed lock, observing host Git state and transporting inputs, Docker mounts, log capture and status propagation.
Retain the existing immutable local image ID override with no registry fallback.
Keep the command and exit status in the same parsed shell unit to preserve the mid-build edit fix.
Do not download or evaluate a host script from the image.

### Separate source transport from build policy

For verification, resolve HEAD once and stream Git archives from the selected commits.
Check the viewer root and gitlink before Maven starts and never initialise or update it implicitly.
For installation, pass NUL-delimited Git index entries from the host so ordinary clones, worktrees and nested submodules need no container-visible Git metadata.
Move the Python staging logic into a separate network-disabled image invocation with read-only source access.
Only the staging process needs to see working files.
Give the networked build process only the completed source copy and, for install, the dedicated writable cache.
Reject traversal, symlink escapes, conflicts and partial transfers before Maven starts.
Never mount host home directories, SSH agents, Docker sockets or release credentials.
Use the same immutable image identity for staging and building.

A direct writable checkout mount would let Maven alter developer files and make ignored markers affect selection.
Preserve the fresh home, non-root execution, host cache ownership and existing cache location.
Support directory names with spaces and explicit diagnostics for unavailable Docker, invalid mounts and unsupported platforms.

### Move executable policy with its tests

Port the responsibilities of `scripts/local/stage-install.py`, `scripts/ci/verify-container.sh` and `scripts/ci/check-viewer-tests.py` to the image.
The image owns supplemental-model installation, Mockito resolution, reactor checks, goals, failure phases and test evidence.
Use the checked-out POMs for project-specific versions.
Keep the viewer suite expectations as versioned, non-executable data in core so the sample migrations can change expected modules independently of the image.
Require a well-formed, nonempty set for combined verification and preserve the existing checks for both Node executions and each Java module.
Avoid parsing commands from that data.

The current image builds with `src/main/docker` as its Docker context.
Package the executable and helpers within that context, or update every image build, publication and documented local trial context together.
Keep the image usable without cloning the build-image repository at runtime.

## Risks / Trade-offs

Moving procedures into an image introduces a compatibility boundary.
Test unsupported image versions before a long build and report the requested image and required interface.
Read-only installation staging still sees local files, so restrict it to trusted images, selected paths and no network.
Test that untracked sentinels never enter the staged tree or diagnostic output.
The image owns executable policy while core keeps only the data required by its revision.

## Migration Plan

1. Verify the new image locally against core using a trial shim, including both architectures for image smoke tests.
2. Publish a reviewed, versioned multi-platform image through the existing release process and confirm anonymous access by digest.
3. Adopt the digest, shim and expectation data together in core after all four trials pass.
   Remove the superseded core implementations and migrate their tests.
4. Compare launcher output with the existing CI parser and the documented local workflows.
   Keep native Maven and the 3e workflow unchanged.
5. If adoption fails, revert the core change as a unit, restoring the previous launcher and digest together.
   Retain prior images for older core revisions.
