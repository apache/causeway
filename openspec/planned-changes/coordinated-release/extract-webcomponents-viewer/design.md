## Context

Step 1 introduced the viewer-webcomponents profile and worktree marker.
The viewer still inherits causeway-parent via ../../parent/pom.xml and several launchers assume a Causeway checkout.
Both Antora playbooks read viewers/webcomponents/adoc from the parent repository.
A Git link points to a commit in another repository and does not embed its files in the parent Git tree.
The local viewer checkout has no commits, which does not establish the current state of the public repository.

## Goals / Non-Goals

Give the viewer an independently buildable and maintainable history while preserving its place in the optional framework reactor.
Keep existing public coordinates, sample applications, frontend assets, licences and behaviour.
Leave the four app repositories, Dependabot rollout, release automation and consumer contract testing to their roadmap steps.

## Decisions

### Preserve the source before adapting it

Use an isolated clone and a history filter such as git-filter-repo to promote the viewer subtree to the child root.
A snapshot import loses attribution and earlier revisions.
Inspect path moves and mixed commits explicitly, since following a single POM can lead into unrelated copied templates.
Record source SHA, selected paths, tool version, reproducible invocation, revision map and reasons for any pruned commits.
Compare the unadapted child tree with the source subtree, including executable bits, symlinks and binary assets.
Introduce licences, repository configuration, build repairs and specification moves in traceable follow-up commits.
Never rewrite Causeway history or overwrite existing child history.

### Support two build contexts

Keep explicit versions and resolve the viewer parent from the framework reactor or installed artifacts without relying on unrelated files above a standalone checkout.
Audit the BOM against the six library modules, preserving existing coordinates and sample deployment exclusions.
Build core first into an isolated Maven repository, then verify a fresh child clone using that repository.
Repeat from a clean parent checkout using the pinned viewer and the step 1 selection methods.
Repeat the step 2a baseline, including HTMX tests and separate Vue validation and packaging checks, in both build contexts.
Run frontend asset checks and exercise GraphQL integration without requiring external app checkouts.

### Assign each requirement one owner

Inventory current requirements, supporting files and pending plans by behaviour.
Keep GraphQL provider semantics, framework selection and integration in Causeway.
Move viewer rendering, frontend and embedded sample contracts and plans to the child, adjusting paths relative to its root.
Split mixed documents by requirement and retain stable references to the original archived evidence in Causeway.
The obsolete HTMX reactor clause is superseded by optional-submodule-builds and the integration delta in this change.
Apply that delta before retiring the corresponding source spec.
Keep a migration index linking source revisions to child destinations so future archive sync cannot recreate a second authoritative copy.
Prepare linked child OpenSpec work once the extracted checkout exists.

### Keep documentation reproducible

Update both site and verification playbooks to consume documentation from the selected child revision.
Check navigation and links in core-only and populated checkouts.
Avoid floating branch references that silently substitute a different version of the documentation.

## Risks / Trade-offs

- Concurrent viewer edits could be lost during extraction.
  Recompare the source tree immediately before cutover and replay any intervening work.
- Cached snapshots can hide missing parent or BOM dependencies.
  Verify both builds with isolated caches and explicit framework versions.
- An unpushed child SHA makes fresh clones unusable.
  Verify public retrieval from a clean checkout before changing the parent.
- A partial migration can strand requirements.
  Validate both OpenSpec trees and compare the ownership inventory before retiring source copies.

## Migration Plan

1. Confirm the separate step 2a merge and reproduce its passing suite at the intended source SHA before rehearsing extraction.
   If the source advances, re-establish the baseline before filtering again.
   Compare the extracted viewer with the baseline before publishing and repeat with the parent pin before cutover is accepted.
2. Publish the reviewed child history through the agreed Apache repository process and verify the exact commit is reachable.
3. Replace the tracked directory with the direct HTTPS submodule at the same path, update documentation and reconcile specification ownership.
4. Repeat clean-checkout verification with and without the child.
   To roll back, revert the parent cutover and associated ownership changes together, restoring the previous tracked tree and retaining the published child history.

## Open Questions

Confirm the destination repository's current refs, write permissions and initial publication process before publishing.
