# Transferring OpenSpec history between repositories

Use this procedure when moving a component or application into a separate repository.
The [viewer transfer](viewer-archives.md) is the worked example.

## Identify the boundary

1. Record a full source SHA, both clean worktree heads, the current gitlink and any existing destination archives.
2. Start with the current capability ownership list and inspect every archive's specs, supporting files and references, including changes with no spec deltas.
3. Identify viewer-only or app-only changes, mixed records and unrelated work.
   Retain mixed records in the parent and label historical copies in the destination.
   Resolve name collisions explicitly before importing.
4. Include earlier active and retired draft paths with their archived successors, checking rename history and excluding paths still present as live drafts.
   Build a path list with one directory per line including the trailing slash.
   Check that the final selected trees still match the source snapshot and that there are no local edits or ignored files to lose.
5. Check historical manifests and fixtures against the destination's CI, inventory checks and update jobs.
   Historical experiments must remain reproducible without joining the live build.

## Extract and compare

Use a complete, disposable Git clone for filtering.
Set source to the full source commit and paths to the absolute path of the selected path list.
Use a new branch and leave all published refs untouched.

```bash
git branch archive-import "$source"
git filter-repo --refs refs/heads/archive-import --paths-from-file "$paths" --preserve-commit-hashes
git ls-tree -r --name-only archive-import
awk 'NR == 1 || $2 !~ /^0+$/' .git/filter-repo/commit-map
```

Inspect every surviving path and the paths touched throughout the filtered history.
Keep the nonzero mapping rows and compare author names, emails and dates for each pair.
Use a scratch clone if the filter's fresh-clone check rejects an existing checkout.
Compare every selected tree object with its destination counterpart, including file modes, hidden files and supporting evidence.
The [viewer history record](https://github.com/apache/causeway-viewer-webcomponents/blob/8fb29ae7b356d356aebe39686a16399754bf7199/migration/archive-history.md) includes the exact input files and verification commands.

## Integrate and publish

Fetch the filtered branch into the new component's clean topic branch and inspect the staged result before completing the merge.
Set filtered to the path of the disposable clone.

```bash
git fetch --no-tags "$filtered" refs/heads/archive-import
git merge --no-ff --no-commit --allow-unrelated-histories FETCH_HEAD
git diff --cached --stat
```

Preserve both parents through publication so the filtered commits remain reachable.
Check representative files with git log --follow and ensure the imported tip is an ancestor of the published branch.
Validate relative links, compare live specs and dependency inventory before and after, and run strict OpenSpec checks in each checkout.
Record original source links and local destinations.
Only remove exclusive paths that have matching verified destination trees.
Publish and verify the component first, then submit the parent removal separately.
Advancing the framework gitlink requires a separate integration decision.

## Recovery

If publication fails, retain the original paths in the parent.
If a published removal must be reversed, restore only its exclusive paths from the preceding parent revision and restore the index links in the same change.
Recheck original tree identities before submitting the recovery.
Do not rewrite either repository's published history.
