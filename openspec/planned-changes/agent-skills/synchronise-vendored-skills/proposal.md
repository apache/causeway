# Synchronise vendored files and record revisions

[Agent skills roadmap](../README.md) · Step 2 · apache/causeway-agent-skills

## Why

A maintainer needs to update a checkout predictably without overwriting local skills or requiring contributors to install a distribution tool.

## What changes

- Provide `scripts/sync.sh` in the source repository with a preview and an explicit update mode.
  Select a consumer directory and a reviewed source commit.
- Copy shared skills and standards into the consumer's `.agents/` tree as ordinary files.
  Write a deterministic `.agents/upstream.lock` recording the source, full commit ID and managed paths with content hashes.
- Allow first adoption of identical existing files.
  Report conflicting local edits, path collisions and unsafe symlink destinations before changing files.
  Remove obsolete managed files only when they still match the previous lock.
- Leave unrelated files, local skills, `AGENTS.md`, OpenSpec artifacts and Git staging decisions to the consumer.

## Acceptance

Exercise first adoption, a repeat with no diff, an upgrade with a rename and deletion, a local conflict and a rollback in a disposable repository.
Show that preview and rejected updates leave the checkout unchanged.
Verify that a fresh clone of the resulting commit works without the source repository.
