# Archive transfer checks

Use full local clones with Git and OpenSpec.
Set VIEWER to the absolute viewer clone path containing the import.
Run from the framework root.

## MT-1 — Ownership

[Archive ownership and transfer](specs/viewer-archive-migration/spec.md#requirement-archive-ownership-and-transfer)

**Given** the source snapshot f1ebab1e02c and pre-transfer Causeway tree 51e07ffb8cd.

**When** following the [inventory](../../../viewer-archives.md) and comparing the original 91 indexed changes with the viewer capabilities and deltas in each archive.

**Then** 72 changes contain viewer deltas only and 19 also cover GraphQL provider or Reference Application behaviour.
The other 57 records remain with Causeway, including the integration and build baseline work.

Result:

## MT-2 — Paths and recovery

[Archive ownership and transfer](specs/viewer-archive-migration/spec.md#requirement-archive-ownership-and-transfer)

**Given** the published core and viewer histories in disposable checkouts.

**When** comparing the original and imported trees as follows.

```bash
set -e
git -C "$VIEWER" merge-base --is-ancestor a010c5c origin/main
while read -r tree name; do
    path=openspec/changes/archive/$name
    test "$(git rev-parse "f1ebab1e02c:$path")" = "$tree"
    test "$(git -C "$VIEWER" rev-parse "a010c5c:$path")" = "$tree"
done < "$VIEWER/migration/archive-trees.txt"
git diff --exit-code 51e07ffb8cd 68b2fbb866b -- openspec/specs .gitmodules viewers/webcomponents
```

**Then** every comparison passes before archive sync.
All 76 retained directories match the originals and the shared records are linked locally.
Check the published viewer ancestry as described in the [transfer procedure](../../../archive-transfer.md).
The viewer merge commit must be reachable from its origin/main.
Discard the disposable clones after verification.

Result:
