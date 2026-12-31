## Context

Core at `1c73844eb9c` has nine local skills and two standards from the [initial import](../archive/2026-12-31-establish-shared-skills/design.md).
The [sync design](../archive/2026-12-31-synchronise-vendored-skills/design.md) separates maintained files from consumer instructions.
Core's viewer gitlink currently selects `c081e904a4f`, which predates viewer adoption.

## Goals / Non-Goals

Demonstrate a no-rewrite migration and verify both harnesses with and without legacy discovery paths.
Leave the viewer pin, shared source, global configuration, Claude support and further rollouts outside this change.

## Decisions

### Freeze the source for both consumers

Use the merged [shared revision](https://github.com/apache/causeway-agent-skills/commit/55d9a3a451f65ca50c9bae48f88ee7e0e3ee1c59) even if local main advances.
From each consumer root, point `tool` at the reviewed shared checkout's `scripts/sync.sh`.

```sh
revision=55d9a3a451f65ca50c9bae48f88ee7e0e3ee1c59
"$tool" --revision "$revision"
"$tool" --revision "$revision" --apply
"$tool" --revision "$revision"
```

Omit `--harness` in both repositories.
Expect 14 identical files and four additions in core, comprising the lock and three notices.
Investigate drift before applying.
Compare the managed bytes and modes, both lock files and the clean repeat preview before submitting separate consumer PRs.
Keep local additions outside the managed inventory.

### Establish discovery before retiring links

Use disposable clones and isolated user settings without global Causeway skills or the shared checkout on the discovery path.
Record the actual Codex and Pi versions and enumerate names and source paths using each harness's own discovery output.
Compare core's current layout with a disposable copy lacking `.codex/skills`, `.pi/skills` and `.pi/standards`.
Check live references including prompts and extensions before removing each redundant link.
If a link is necessary, retain it and document the evidence.
Keep Pi's own prompts, notes and extensions.
Treat missing or duplicate shared skills as failed acceptance checks.

### Verify the selected repository

Exercise exploration and independent review against a disposable documentation change with an intentional broken link.
Confirm the harness resolves the local workflow standard, selects core's verification guidance and identifies the defect.
Repeat from the viewer root in a disposable core clone with the companion viewer candidate checked out inside the submodule.
Use the viewer candidate only in the test clone and leave the real gitlink untouched.
Record which repository supplies the skills and verification instructions for each run.

## Risks / Trade-offs

A clean filesystem inventory alone cannot establish live discovery.
Record unavailable harnesses, credentials or model access as verification gaps.
Keep fixtures outside real working trees and revert consumer adoption independently if needed.
