# Archive transfer checks

Use full local clones with Git and OpenSpec.
Set VIEWER to the absolute viewer clone path containing the import.
Run from the framework root.

## MT-1 — Ownership

[Archive ownership and transfer](specs/viewer-archive-migration/spec.md#requirement-archive-ownership-and-transfer)

**Given** the source snapshot f1ebab1e02c and pre-transfer Causeway tree a63101d0720.

**When** following the [inventory](../../../viewer-archives.md) and comparing the original 91 indexed changes with the viewer capabilities and deltas in each archive.

**Then** 72 changes contain viewer deltas only and 19 also cover GraphQL provider or Reference Application behaviour.
The other 57 records remain with Causeway, including the integration and build baseline work.

Result:

## MT-2 — Paths and recovery

[Archive ownership and transfer](specs/viewer-archive-migration/spec.md#requirement-archive-ownership-and-transfer)

**Given** the two transfer branches in disposable checkouts.

**When** comparing the original and imported trees as follows.

```bash
set -e
while read -r tree name; do
    path=openspec/changes/archive/$name
    test "$(git rev-parse "f1ebab1e02c:$path")" = "$tree"
    test "$(git -C "$VIEWER" rev-parse "HEAD:$path")" = "$tree"
done < "$VIEWER/migration/archive-trees.txt"
git diff --exit-code a63101d0720 HEAD -- openspec/specs .gitmodules viewers/webcomponents
```

**Then** every comparison passes before archive sync.
All 76 retained directories match the originals and the shared records are linked locally.
Check publication before merging the parent removal as described in the [transfer procedure](../../../archive-transfer.md).
Public reachability remains *unverified* until the viewer publishes the import.
Discard the disposable clones after verification.

Result:
