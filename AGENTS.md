# Apache Causeway agent guidance

Work from the Git worktree root.
Write Markdown prose with one sentence per source line.
Follow [.agents/standards/commit-messages.md](.agents/standards/commit-messages.md) when creating branches and commits.

## OpenSpec

OpenSpec is optional.
For OpenSpec work, follow the [workflow standard](.agents/standards/openspec-workflow.md) and the local skills in `.agents/skills/`.
Start with `$openspec` for routing or `$openspec-oneshot` to run or resume a change through archive.
Keep one active change per worktree.
Use separate worktrees for parallel changes.

By default, have a second agent independently run `openspec-review` after implementation and before archive.
Commit its report separately and do not push unless requested.
Keep current specs and archived changes together in version control.

## Verification by scope

Run applicable checks automatically unless the user declines.
Report commands run, failures and anything left unverified.

- For Java changes, check `mvn --version` and the compiler release in `parent/pom.xml` (currently Java 21).
  From the root, select affected modules by path, including relevant consumers and regression tests.
  For example, use `mvn -pl extensions/core/commandlog/applib -am test-compile` for each implementation commit and `mvn -pl extensions/core/commandlog/applib -am verify` for the final tree.
  Replace the example path with the affected modules, separated by commas.
  The `-am` option builds prerequisites.
  Select downstream consumers explicitly.
- For changes spanning the reactor or shared build configuration, use `mvn -Dmodule-all verify` when scoped checks are insufficient.
  Follow the active CI workflow for additional flags, including `-Dmaven.compiler.proc=full` on JDK 23 and later.
- For persistence or viewer changes, include relevant integration tests and describe any database, browser or running application needed to reproduce the behaviour.
- For OpenSpec changes, run `openspec validate "<name>" --type change --strict` before archive and validate affected main specs after sync.
  For documentation or agent instructions alone, check links, examples, skill references and formatting without a Java build.
- Check the resulting diff with `git diff --check` and staged changes with `git diff --cached --check`.

## Updating shared skills

The [lock](.agents/upstream.lock) records the reviewed [shared skills](https://github.com/apache/causeway-agent-skills) revision.
Propose shared changes upstream and keep project instructions here.
From this repository root, set `tool` to the reviewed checkout's absolute `scripts/sync.sh` path and `revision` to its full commit ID.
Preview with `"$tool" --revision "$revision"`, review the diff, then run `"$tool" --revision "$revision" --apply` and repeat the preview.
Use the default layout without `--harness` and commit the managed files and lock together.
