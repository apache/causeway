# Manual checks for skill synchronisation

Use Bash, Git and Python 3 on macOS or Linux with the step 2 branch of apache/causeway-agent-skills.
Run from the shared checkout and use only disposable targets.
The commands assume local main has the shared payload and the current branch has the tool.

```sh
source_root=$(pwd -P)
tool="$source_root/scripts/sync.sh"
sandbox=$(mktemp -d)
git init -q -b main "$sandbox/consumer repo"
cd "$sandbox/consumer repo"
```

## MT-1 — Deterministic skill distribution

**Given** the empty target above and a separate shared checkout.

**When** running `"$tool"` with no flags and then checking `git status --short`.

**Then** the preview lists additions including notices, nested resources and the lock.
Its revision matches `git -C "$source_root" rev-parse refs/heads/main` and the target remains empty.
Try `"$tool" --revision missing-branch --apply` and confirm a failure without writes.

Result:

## MT-2 — Reproducible consumer lock

**Given** a preview from MT-1 with the full commit ID saved as `revision`.

**When** running `"$tool" --revision "$revision" --apply` twice and inspecting `.agents/upstream.lock`.

**Then** the first run creates ordinary files and a versioned JSON inventory with the exact source commit, sorted paths, modes and SHA-256 hashes.
The second reports an unchanged target and creates no diff.
From another empty consumer compare the resulting lock bytes after using an explicit `--target` with the same revision.
Check that `git diff --cached` remains empty.

Result:

## MT-3 — Preserve consumer ownership

**Given** the populated target, save a copy of the lock outside the consumer and add a local `AGENTS.md` and `.agents/skills/local/SKILL.md`.

**When** editing `.agents/standards/commit-messages.md` and running both preview and apply.

**Then** each fails with the path and reason, preserving the local edit, local additions, index and lock.
Restore the edited file and repeat with a malformed lock.
Restore the saved lock after checking the diagnostic.

Result:

## MT-4 — Optional harness links

**Given** the restored target with no selected harness and its local skill.

**When** running `"$tool" --harness claude`, then `"$tool" --harness claude --apply` and finally `"$tool" --apply`.

**Then** only the explicit application creates relative links under `.claude/skills/` for shared skills.
The final run retains the preference and reports no changes.
Replace one managed link with a different target and confirm both modes reject it without updating the lock.

Result:

## MT-5 — Updates, recovery and independent clones

**Given** the shared repository and its disposable integration fixtures.

**When** running `python3 -B tests/test_sync.py -v` from the shared root.

**Then** the suite demonstrates first adoption, dirty source isolation, a moving branch, upgrades, renames, removals, rollback, conflict handling, write recovery and a fresh clone with the source unavailable.
Inspect the failure simulation to confirm originals are restored if installing the lock fails.
Discard only the temporary sandbox created above after leaving it.

Result:

## Scope

The offline suite and a read-only core preview were exercised locally.
Live harness discovery and real consumer adoption remain *unverified* until the pilot.
