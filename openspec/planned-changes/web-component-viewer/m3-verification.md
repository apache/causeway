# CAUSEWAY-4056 release verification

After publishing the UI bundle, repeat the menu checks using the remote bundle selected by both unmodified playbooks and record its identity.
Build both sites with and without the pinned viewer.
Check HTMX and Vue installation links only appear with the viewer and SecMan Spring Authentication always opens the local account guide.

## Verify the M3 candidate

- [ ] Resolve all five viewer libraries and the framework SecMan extension and render an object and invoke an action in independent HTMX and Vue applications with fresh caches against the actual candidate and check for snapshot leakage.
- [ ] Record candidate coordinates, Vue package provenance, framework and viewer revisions, UI bundle identity, site checks and consumer results separately from rehearsal evidence.
