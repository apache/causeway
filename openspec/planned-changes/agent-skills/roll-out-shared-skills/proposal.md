# Roll out to other Causeway repositories

[Agent skills roadmap](../README.md) · Step 4 · Participating maintainers

## Why

Repositories have different build procedures and may adopt the common workflow at different times.

## What changes

- Invite HelloWorld, SimpleApp, Petclinic, ReferenceApp, build-image, workspace and Antora maintainers to adopt the pilot revision or a later reviewed revision.
- Record participation, local exceptions and the adoption PR for each repository.
  Exclude generated content from the rollout.
  Step 4d covers the maintained tooling on the two site publishing branches.
- Tailor each consumer's `AGENTS.md` to its own tools and checks.
  Preserve the normal clone and build experience for contributors who do not use agents.

## Acceptance

For each participating repository, verify skill discovery from a clean checkout, local validation guidance and a repeat sync with no changes.
Demonstrate that one repository can defer an update while another adopts it.

## 4a Build image and release workspace

Both repositories use the [pilot revision](https://github.com/apache/causeway-agent-skills/commit/55d9a3a451f65ca50c9bae48f88ee7e0e3ee1c59) without harness links.
Each keeps its own `adopt-build-and-workspace-skills` spec change and verification evidence.
Track adoption separately from local archive completion.

| Repository | Local verification guidance | Adoption PR |
|---|---|---|
| [causeway-build-image](https://github.com/apache/causeway-build-image) | Docker build and offline smoke checks for image changes | Merged into `main` |
| [causeway-workspace](https://github.com/apache/causeway-workspace) | Documentation checks while the workspace has only a placeholder README | Merged into `main` |

## 4b Applications

Target each application's active development branch for the 4.0.0-M3 release cycle.
Skip v2, v3 and existing release branches.

All four applications use the [pilot revision](https://github.com/apache/causeway-agent-skills/commit/55d9a3a451f65ca50c9bae48f88ee7e0e3ee1c59) without harness links.
Each records its verification and review in the local `adopt-application-skills` archive.
Use `CAUSEWAY-4088-adopt-application-skills` as the source branch for each PR.

| Application | Git base | Local verification guidance | Adoption PR |
|---|---|---|---|
| HelloWorld | `origin/v4-jpa-SNAPSHOT` | Java 21, single-module Wicket application | Merged |
| SimpleApp | `origin/v4-jpa-SNAPSHOT` | Java 21, domain and web application tests | Merged |
| Petclinic | `origin/main` | Java 11, six-module reactor before migration to v4 | Merged |
| ReferenceApp | `origin/master` | Java 25 compiler per the POM despite the README listing Java 21 | Merged |

After 4b, follow the [application branch and release naming plan](../../coordinated-release/standardise-application-branches/proposal.md).
Keep the targets above until each repository switches over, then update its skill automation target.

## 4c Antora

The [Antora UI repository](https://github.com/apache/causeway-antora) uses the same pilot revision as the applications.
The local `adopt-antora-skills` archive records discovery and repeat application checks.
Its guidance distinguishes Gulp preview and packaging from Antora documentation rendering.
The tracked UI bundle and generated publishing branches remain unchanged.

The adoption PR from `CAUSEWAY-4088-adopt-antora-skills` merged into `master`.

## 4d Site staging and production

Maintainers adopted the [pilot revision](https://github.com/apache/causeway-agent-skills/commit/55d9a3a451f65ca50c9bae48f88ee7e0e3ee1c59) in [causeway-site](https://github.com/apache/causeway-site) with independent changes for each publishing branch.
The rollout excluded `master`.
Both changes were limited to agent instructions, the shared distribution and OpenSpec files.
A merge to either target can publish the site and requires separate coordination.

| Target | Feature branch | Adoption PR |
|---|---|---|
| `asf-staging` | `CAUSEWAY-4088-adopt-asf-staging-skills` | Merged |
| `asf-site` | `CAUSEWAY-4088-adopt-asf-site-skills` | Merged |
