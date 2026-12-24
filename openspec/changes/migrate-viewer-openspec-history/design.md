## Context

The step 2b migration index identifies 91 distinct Causeway changes at f1ebab1e02c.
It links the original tree so old references can survive a move.

## Goals / Non-Goals

Make history discoverable offline without changing the current specifications, published history or the parent gitlink.
Do not run old demonstration projects or update dependencies inside historical evidence.

## Decisions

Classify by capability delta and check the mixed records individually.
Keep complete mixed documents together because their scenarios and supporting evidence span repositories.
Causeway retains the original mixed archives and the viewer holds a historical snapshot.
Each live specification still has one owner.

Use a disposable source clone and filter only selected archive paths and their prior active and retired draft paths.
Verify exact tree IDs, author metadata and a source-to-filtered commit map before joining the history with a merge.
Preserve directory names and historical reproduction instructions.
Link new indexes to local files and immutable source destinations.

## Risks / Trade-offs

An imported experiment can look like a live package.
Exclude only archived paths from the viewer inventory and test that new live inputs still fail coverage.
A squash merge would discard imported ancestry.
Use a merge preserving both parents and verify the viewer publication before merging any parent removal.
Restore missing evidence from the recorded original revision if rollback is needed.
