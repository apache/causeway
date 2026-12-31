# Shared Causeway agent skills

[Active roadmaps](../../planned-changes/README.md) · CAUSEWAY-4088 · Complete

A contributor should be able to clone a Causeway repository and use its reviewed OpenSpec skills in Codex or Pi immediately.
Each repository commits ordinary files alongside its sources.
Using the shared skills requires no submodule, symlink, global skill installation or synchronisation command after cloning.
Contributors still need the tools used by the selected workflow, including the OpenSpec CLI.

## Completed rollout

| Step | Proposal | Owners | Status |
|---|---|---|---|
| 1 | [Establish the shared source](../../changes/archive/2026-12-31-establish-shared-skills/proposal.md) | causeway-agent-skills | Archived |
| 2 | [Synchronise vendored files and record revisions](../../changes/archive/2026-12-31-synchronise-vendored-skills/proposal.md) | causeway-agent-skills | Archived |
| 3 | [Pilot adoption in core and viewer](../../changes/archive/2026-12-31-adopt-in-core-and-viewer/proposal.md) | causeway and causeway-viewer-webcomponents | Archived |
| 4a | [Build image and release workspace](roll-out-shared-skills/proposal.md#4a-build-image-and-release-workspace) | Build-image and workspace maintainers | Archived and merged |
| 4b | [Applications](roll-out-shared-skills/proposal.md#4b-applications) | Application maintainers | Archived and merged |
| 4c | [Antora](roll-out-shared-skills/proposal.md#4c-antora) | Documentation maintainers | Archived and merged |
| 4d | [Site staging and production](roll-out-shared-skills/proposal.md#4d-site-staging-and-production) | Site maintainers | Archived and merged |

Future upstream reconciliation and consumer updates belong to [apache/causeway-agent-skills](https://github.com/apache/causeway-agent-skills).
Its maintenance roadmap lives under `openspec/planned-changes/`.

## Ownership and updates

| Location | Responsibility |
|---|---|
| [apache/causeway-agent-skills](https://github.com/apache/causeway-agent-skills) | Maintain shared `skills/`, `standards/` and the maintainer's `scripts/sync.sh`. |
| Consumer `.agents/skills/` and `.agents/standards/` | Commit copies of the shared files alongside local additions. |
| Consumer `.agents/upstream.lock` | Identify the source repository, reviewed commit and files managed by synchronisation. |
| Consumer `AGENTS.md` | Describe local build, validation and contribution conventions and refer to shared standards. |
| Consumer `openspec/` | Keep local specifications, active changes, archives and plans under local ownership. |

Make shared fixes once in the source repository.
Initially a maintainer runs the sync script against a consumer checkout and opens a PR containing the file changes and lock update.
Each consumer chooses when to adopt a revision and can revert the PR independently.
Keep harness-specific prompts and extensions local unless a later proposal explicitly includes them.
