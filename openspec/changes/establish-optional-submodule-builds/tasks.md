## 1. Establish reactor selection checks

- [x] 1.1 Capture existing default, module-all and skip.essential reactor membership in a repeatable build check.
- [x] 1.2 Provide isolated test layouts for absent and populated optional paths without disturbing developer checkouts.

## 2. Implement optional viewer aggregation

- [x] 2.1 Declare the viewer once in the root viewer-webcomponents profile with file activation and ignore the local viewer marker.
- [x] 2.2 Verify the baseline with and without viewer sources, including populated application paths and reserved app markers.
- [x] 2.3 Check explicit selection, marker creation and removal, and combined selection with module-all for duplicate or missing projects.
- [x] 2.4 Assert that both selection methods fail with a path-specific diagnostic when the viewer POM is missing.

## 3. Document contributor workflows

- [x] 3.1 Add the five paths and public URLs to the contributor build guide, identifying current and future checkout layouts.
- [x] 3.2 Document selective initialisation, pin verification, branching and submission of a reachable child revision for parent integration.
- [x] 3.3 Document local and CI activation, marker removal, missing-source recovery and the separate application build boundary.
- [x] 3.4 Exercise the documented activation examples against the current tree and record any viewer compilation failures separately from selection checks.
