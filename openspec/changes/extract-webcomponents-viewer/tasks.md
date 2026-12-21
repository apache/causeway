## 0. Confirm the step 2a baseline

- [x] 0.1 Record the exact extraction SHA descended from PR #3991 and reproduce the step 2a checks there before filtering any history.
- [x] 0.2 Compare all 11 viewer projects, Java and Node totals, skips, assets and all four browser suites with the recorded baseline and stop on any unexplained difference.

## 1. Rehearse history extraction

- [x] 1.1 Inspect destination refs and record the source revision, relevant earlier paths and mixed-history boundaries.
- [x] 1.2 Reproduce the filtered import in an isolated clone and retain the tool version, invocation and revision mapping.
- [x] 1.3 Compare the imported tree with the original subtree and trace representative Java, frontend and sample histories.

## 2. Prepare the standalone viewer

- [x] 2.1 Adapt parent resolution, licences, build instructions and launchers to the child root while retaining integrated operation.
- [x] 2.2 Audit BOM coverage, version alignment, library coordinates and sample deployment exclusions.
- [x] 2.3 Run the step 2a suite in the standalone child against freshly installed framework artifacts without sibling checkouts.
- [x] 2.4 Compare standalone module coverage, test outcomes and packaged assets with the passing baseline and investigate differences.
- [x] 2.5 Add standalone child CI and verify that it records both SHAs, installs core without the viewer and tests the child using the isolated repository.

## 3. Establish ownership and documentation

- [x] 3.1 Inventory viewer specifications, mixed contracts, supporting files, plans and archived evidence by owner.
- [x] 3.2 Establish the child OpenSpec tree and migrate viewer-owned material with corrected paths and a source-to-destination index.
- [ ] 3.3 Verify single ownership, retained GraphQL contracts and historical references across both repositories.
- [x] 3.4 Prepare the root site.yml and both Antora playbooks to resolve pinned viewer navigation and check core-only documentation dependencies.

## 4. Integrate the published revision

- [x] 4.1 Recheck source and destination refs, reconcile intervening edits and repeat the baseline and import comparison if the source changes.
- [ ] 4.2 Publish the reviewed child history and mapping through the agreed Apache process without overwriting destination refs.
- [ ] 4.3 Verify the exact child revision is retrievable from a fresh public HTTPS clone before changing the parent.
- [ ] 4.4 Replace the tracked directory with the pinned direct HTTPS submodule and update contributor guidance.
- [ ] 4.5 Verify clean default and module-all core builds without the viewer and check missing-checkout diagnostics.
- [ ] 4.6 Initialise only the viewer, compare its SHA with the pin and verify profile, marker and combined selection.
- [ ] 4.7 Repeat the baseline against the integrated pin, compare coverage and results, confirm application-level HTMX opt-in and check the pinned documentation build.
- [ ] 4.8 Confirm that integrated documentation rejects a mismatched child HEAD and that core-only verification still works without viewer content.
