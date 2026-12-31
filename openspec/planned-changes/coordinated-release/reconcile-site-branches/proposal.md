# Reconcile site branches with master

[Coordinated release roadmap](../README.md) · CAUSEWAY-4087

Reconcile each publishing branch with `master` independently of the skills rollout.
Prefer merge commits so existing public history remains intact.
Use separate review branches and coordinate any publication with site maintainers.

Before the skills adoption PRs merged, a local `git merge-tree --write-tree` rehearsal against `origin/master` at `84e324b3ca` on 2026-12-31 found the following.

| Target | Target-only commits | Master-only commits | Rehearsal |
|---|---:|---:|---|
| `asf-site` at `9765ebae61` | 124 | 2 | Clean merge affecting only `.asf.yaml` |
| `asf-staging` at `7864bbfb0f` | 34 | 26 | 1,067 conflicting paths across `content/`, `latest/` and `copyover.sh` |

Refresh both comparisons before implementation.
Check the separate unpublished staging commit `d91661e936` with its owner before deciding whether to include it.
Preserve branch-specific publishing rules and review the protection rules from `master`.
For staging, compare the whole proposed tree, including automatically merged paths.
Keep current generated output and review script and search configuration changes explicitly.
Verify that the reconciled branches contain the intended master history and that the final diffs contain only approved changes.
