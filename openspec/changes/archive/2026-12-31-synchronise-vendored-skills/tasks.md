## 1. Read the reviewed source in apache/causeway-agent-skills

- [x] 1.1 Add the executable `scripts/sync.sh` entry point with help, current-directory and source `main` defaults, optional `--target`, `--revision` and `--harness`, default preview and explicit `--apply`.
- [x] 1.2 Validate the separate consumer root, resolve and report the source commit once per invocation and read committed file bytes and modes from the source Git objects, including nested resources and notices.
- [x] 1.3 Generate the deterministic JSON lock and verify previous ownership against the recorded source revision.

## 2. Plan and apply safe changes

- [x] 2.1 Classify additions, identical adoptions, updates, removals and unchanged files in a stable preview with actionable diagnostics.
- [x] 2.2 Reject unsafe paths, unexpected symlinks, collisions, edited or missing managed files, invalid locks and conflicting index entries before writing.
- [x] 2.3 Apply the validated plan with no-op detection, individual file replacement, failure recovery and lock publication last.
- [x] 2.4 Implement opt-in Claude relative links, recorded preferences and lifecycle checks for managed links only.

## 3. Exercise disposable consumers and document maintenance

- [x] 3.1 Test empty and pre-populated consumers, spaces in paths, dirty source isolation, matching lock bytes across clones and repeat runs without writes.
- [x] 3.2 Test upgrades, renames, removals, revision-only changes and rollback while preserving local additions, unrelated staged edits and Git refs.
- [x] 3.3 Check unchanged consumer snapshots after previews and rejected plans, including unavailable history, malformed manifests, traversal, symlinks and mixed valid and conflicting changes.
- [x] 3.4 Simulate a write failure and verify recovery, then prove a fresh clone of a successful update resolves all shared references without the source checkout.
- [x] 3.5 Test invocation from a consumer root, explicit overrides, a different checked-out source branch, missing main and applying a previewed ID after main advances.
- [x] 3.6 Test core and viewer defaults without harness changes, Claude opt-in and repeat updates, obsolete links, unknown harnesses, collisions and retargeted links.
- [x] 3.7 Document prerequisites, command examples, exit codes, lock contents, conflict resolution and recovery in the shared repository README.
