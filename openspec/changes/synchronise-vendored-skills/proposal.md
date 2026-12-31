## Why

[Step 1](../archive/2026-12-31-establish-shared-skills/proposal.md) established a shared source for nine OpenSpec skills and two standards.
[Step 2 of the agent skills roadmap](../../planned-changes/agent-skills/README.md) lets maintainers adopt a reviewed revision without losing repository-specific work or requiring contributors to run an installer.

## What Changes

- Add `scripts/sync.sh` to [apache/causeway-agent-skills](https://github.com/apache/causeway-agent-skills) with a read-only preview by default and explicit application to one consumer checkout.
  Run it from the consumer root to preview the shared repository's local `main` with no arguments.
  Keep `--target` and `--revision` as optional overrides.
- Offer `--harness claude` for consumers that need relative skill links.
  Core and viewer use the default layout without requesting compatibility links.
- Copy the selected commit's skills, standards and distribution notices as ordinary files and record their provenance and content hashes in `.agents/upstream.lock`.
- Adopt identical existing files, report conflicts before writing, and retire only unchanged files owned by the previous revision.
- Demonstrate first adoption, repeatability, upgrades, rollback and standalone cloning in disposable Git repositories.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `shared-agent-skills` gains requirements for deterministic distribution, safe updates, optional compatibility links and independent consumer checkouts.

## Impact

[CAUSEWAY-4088](https://issues.apache.org/jira/browse/CAUSEWAY-4088) keeps the OpenSpec record in core and the tool, tests and instructions in the shared repository.
Only maintainers running the tool need its dependencies.
The tool leaves Git staging, commits and publication to the maintainer.
No real consumer is updated here.
The core and viewer pilot belongs to step 3 and automated PRs to step 5.
