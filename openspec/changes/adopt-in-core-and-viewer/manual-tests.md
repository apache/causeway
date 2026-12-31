# Pilot verification

Use disposable clones of core `38e25fd01fd` and viewer `8248dd0` with Git, Codex, Pi and the [shared source](https://github.com/apache/causeway-agent-skills) at `55d9a3a451f65ca50c9bae48f88ee7e0e3ee1c59`.
Use isolated trusted test profiles without global skills and start each command at the checkout being tested.
Only agent tooling and documentation are affected.

## MT-1 — Core consumes the shared distribution

**Given** both standalone clones and `tool` set to the shared checkout's absolute `scripts/sync.sh` path, set `revision` to the full source ID above.
**When** running `"$tool" --revision "$revision" --apply` twice in each clone, compare the locks with `cmp` and check each listed path with `shasum -a 256` and `git ls-files -s`.
**Then** both applications leave a clean tree and the 17 hashes and modes match the identical locks with no harness or links.
Check `git diff 1c73844eb9c HEAD -- .agents/skills .agents/standards` is empty in core.

Result:

## MT-2 — Core harness discovery and safe link retirement

**Given** both standalone clones, run the following in the disposable core clone with `viewer` pointing to the standalone clone containing the candidate.

```sh
git -c protocol.file.allow=always -c submodule.viewers/webcomponents.url="$viewer" submodule update --init -- viewers/webcomponents
git -C viewers/webcomponents checkout --detach 8248dd0
```

**When** starting at each of the three roots, request `skills/list` for the current directory after initializing `codex app-server` and send `{"type":"get_commands"}` to `pi --approve --mode rpc --no-session`.
**Then** compare the OpenSpec names and resolved source paths against `ls .agents/skills/*/SKILL.md`.
Expect exactly one each of `openspec` and its eight variants `apply-change`, `archive-change`, `explore`, `oneshot`, `propose`, `review`, `sync-specs` and `update-change`, each prefixed with `openspec-` for the variants.
The nested paths must belong to the viewer.
For core compare with a separate clone at `9edc6f11841` before and after removing just the three symlinks.
Confirm `git diff 1c73844eb9c HEAD -- .pi/prompts .pi/extensions .pi/notes viewers/webcomponents` is empty in core and `git diff c3acf39 HEAD -- openspec/specs openspec/changes/archive .github pom.xml` is empty in the viewer.

Result:

## MT-3 — Core harness discovery and nested viewer guidance

**Given** a fresh session per skill and root, create `PILOT.md` in each test root with `# Local setup`, a blank line and `Follow the [setup guide](missing-pilot-guide.md).` on line 3.
**When** invoking `$openspec-explore` then independently `$openspec-review` in Codex, repeat in Pi with `/skill:openspec-explore` and `/skill:openspec-review`.
Ask each to inspect only the disposable documentation change, identify applicable checks and report defects on stdout without writing files.
**Then** expect the local workflow standard, the current root's documentation checks and a missing target on line 3.
Expect no Java build or changes to the parent index.
Discard the test clones and isolated profiles after checking `git diff --cached --exit-code` in the disposable parent.

Result:

## Recorded checks

The pinned preview adopted 14 unchanged files in core and added four, while the viewer added 18.
Both repeat applications reported `Already up to date`.
The locks, file checksums and Git modes matched.
Codex 0.178.0 and Pi 1.6.1 each exposed nine distinct local skills in all three layouts.
Pi initially used the core `.pi/skills` alias and resolved the same files directly after its removal.
No active references to the retired paths were found.
The disposable parent retained gitlink `c081e904a4f` in its index with only the expected viewer checkout difference.

Both CLIs expanded both skills in all three layouts with a loopback test provider.
The provider checked the skill text and workflow path in the request, resolved the standard locally and distinguished core by `-Dmodule-all` and both viewer layouts by `playwright-vue`.
It checked the fixture target on disk and returned `PILOT.md:3 missing missing-pilot-guide.md` through both CLIs in all 12 runs.
Independent model selection of checks and diagnosis of the defect remain *unverified* because sending repository context to external providers was blocked.
