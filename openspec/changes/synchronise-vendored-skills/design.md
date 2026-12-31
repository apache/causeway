## Context

Core already has copies of the shared files and harness links outside `.agents/`.
Other consumers may have only local skills or no `.agents/` directory at all.
The [initial import](../archive/2026-12-31-establish-shared-skills/design.md) preserved nested resources and harness metadata.
A directory replacement would lose local additions and copying a working tree would make results depend on the maintainer's edits.

## Goals / Non-Goals

Produce a small, reviewable consumer diff from a named Git commit, with predictable behaviour on macOS and Linux.
Keep the source and consumer histories independent.
Leave adoption, other harness configuration, upstream template reconciliation and automated PRs to later steps.

## Decisions

### Preview by default

Run the shared script from the consumer worktree root.
For example, from core or viewer in the current checkout layout, use the following commands.

```sh
tool="$HOME/repos/github/apache/causeway-agent-skills/scripts/sync.sh"
"$tool"
"$tool" --apply
git status --short
```

Default the target to the caller's working directory before resolving the script location.
An explicit `--target PATH` overrides it and relative paths start at the caller's directory.
Require a distinct consumer Git worktree root and reject subdirectories without silently redirecting writes.

Default the revision to `refs/heads/main` in the shared clone, even if that clone has another branch checked out.
Resolve `--revision REV` in that same clone and accept a local branch, tag or full commit ID.
Resolve once per invocation, print the full commit ID in preview and apply, and use that ID throughout the run and in the lock.
Fail if the requested revision is absent or ambiguous.
The local branch can lag the remote or advance between commands.
To apply exactly what was previewed, pass the printed commit ID with `--revision` when applying.

Use a thin shell entry point and Python 3 standard library for path handling, JSON and hashing.
This avoids platform-specific shell utilities and keeps the tool out of consumer builds.
Locate the shared repository from the script path independently of the consumer.
Do not fetch, switch branches or execute code from the selected revision.
Read Git tree entries and blob bytes directly, ignoring working changes and untracked source files.

Preview and apply compute the same sorted plan, reporting the revision, affected paths, lock change and any conflicts.
Return zero for a valid preview, successful application or no-op, and nonzero for invalid inputs, conflicts or failed writes.
Preview must also show new files that a plain Git diff would omit.
Apply recomputes the plan before writing.

### Define exactly what the tool owns

Map regular files recursively from `skills/` and `standards/` to matching paths under `.agents/`.
Include the source `LICENSE`, `NOTICE` and `licenses/` files under `.agents/` to travel with redistributed content.
Exclude the shared README, POM, scripts and other source files.
Reject missing required trees or notices, empty skill or standards sets, symlinks, gitlinks and unsupported entries.
Preserve bytes and the Git executable bit.

Use UTF-8 JSON with a fixed field order, two-space indentation, LF and one final newline in `.agents/upstream.lock`.
Include a format version, canonical source identifier `apache/causeway-agent-skills`, full commit ID and a list of files sorted by consumer-relative path.
Each entry records the path, lowercase SHA-256 digest of the exact bytes and Git file mode.
Exclude the lock itself, timestamps, machine paths and local remote URLs.
A new revision with identical payload changes only the lock.

### Optional compatibility links

First adoption without `--harness` manages only the canonical `.agents/` layout.
Core and viewer need no flag and their existing harness links, settings and prompts stay outside the inventory.
For Claude Code, preview with `"$tool" --harness claude` and apply with `"$tool" --harness claude --apply`.
Reject unsupported harness names before writing.

Generate one relative link per shared skill directory with a `SKILL.md`.
For example, `.claude/skills/openspec` points to `../../.agents/skills/openspec`.
Record the selected harness and sorted link paths and literal targets separately from regular files in the lock.
On subsequent runs, omission of the flag retains the recorded selection.
Derive the expected links from the previous source inventory and recorded selection when validating ownership.
Reject unmanaged collisions even for existing links to the intended directory.
Inspect managed links without following them and remove obsolete links only if their literal targets still match the lock.
Include link changes in preview, recovery and no-op checks.

### Preflight the entire plan

For an existing lock, regenerate the expected manifest from its recorded source commit and verify the lock before trusting ownership.
Reject unknown formats, missing history, malformed or duplicate entries and mismatched inventories.
A shallow clone may require the maintainer to fetch the recorded commit separately.
If a tracked lock was locally removed, report a conflict instead of treating the checkout as new.

| Regular payload path | Decision |
|---|---|
| New path, absent | Create |
| New path, identical bytes and mode | Adopt without rewriting |
| New path, different local content or type | Reject |
| Previously managed, unchanged locally | Keep, replace or delete according to the selected revision |
| Previously managed, locally edited, missing or retyped | Reject, including when upstream removed it |
| Outside both inventories | Leave untouched |

Treat a rename as a removal and an addition.
Reject unsafe or ambiguous paths, file and directory collisions, symlink ancestors and unexpected symlink leaves including the lock, and target filesystem aliases before writing.
Check for conflicting staged or unmerged changes on affected paths without requiring unrelated work to be clean.
Report the path, reason and recovery action for conflicts.
Offer no force mode.

### Apply and recover

Prepare replacement files before removing obsolete ones, replace individual files without following links and write the lock last.
Keep backups for recovery from ordinary write errors and report any incomplete restoration.
Avoid writes entirely on a no-op.
Never prune a directory containing local additions or change the consumer index, refs, `AGENTS.md`, OpenSpec files or unmanaged harness files.
The maintainer reviews the result and commits payload and lock together.

## Risks / Trade-offs

A multi-file update cannot guarantee atomicity across a process crash or concurrent edits.
Document single-writer use and inspect affected paths against the previous commit before retrying an interrupted update.
Keep unrelated work intact during recovery.
For a deliberate rollback, select the earlier reviewed commit and use the same preview and apply path.
A fresh clone can use the committed copies even when the source repository is unavailable.
