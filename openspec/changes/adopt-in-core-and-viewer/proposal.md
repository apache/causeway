## Why

[Step 3 of the agent skills roadmap](../../planned-changes/agent-skills/README.md) tests whether ordinary clones of core and the viewer can use the same reviewed OpenSpec workflow without global installation.
Core already ships the skills, so the pilot must demonstrate that adopting the lock preserves current behaviour.

## What Changes

- Use the [step 2 synchroniser](../archive/2026-12-31-synchronise-vendored-skills/proposal.md) at the shared revision specified in the design to adopt identical files, distribution notices and the lock.
- Keep core verification guidance in `AGENTS.md` and explain how to maintain the vendored files.
- Test Codex and Pi discovery from clean clones, including a nested viewer, and retire only proven redundant links.
- Compare the managed files and lock with the companion `adopt-in-core-and-viewer` change in [apache/causeway-viewer-webcomponents](https://github.com/apache/causeway-viewer-webcomponents).

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `shared-agent-skills` adds core adoption, harness discovery and repository boundary checks.

## Impact

[CAUSEWAY-4088](https://issues.apache.org/jira/browse/CAUSEWAY-4088) uses one independently reviewable change per consumer.
Core keeps its viewer gitlink, CI, Maven build, Pi prompts and extensions unchanged.
No compatibility links are requested from the sync tool.
