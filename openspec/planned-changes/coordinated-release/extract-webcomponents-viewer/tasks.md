## 0. Confirm the step 2a baseline

- [ ] 0.1 Confirm the independent build-health merge and reproduce the recorded checks at the exact source SHA before filtering any history.
- [ ] 0.2 Stop on any failure or unexpected coverage loss and resolve it separately before extraction.

## 1. Rehearse history extraction

- [ ] 1.1 Inspect destination refs and record the source revision, relevant earlier paths and mixed-history boundaries.
- [ ] 1.2 Reproduce the filtered import in an isolated clone and retain the tool version, invocation and revision mapping.
- [ ] 1.3 Compare the imported tree with the original subtree and trace representative Java, frontend and sample histories.

## 2. Prepare the standalone viewer

- [ ] 2.1 Adapt parent resolution, licences, build instructions and launchers to the child root while retaining integrated operation.
- [ ] 2.2 Audit BOM coverage, version alignment, library coordinates and sample deployment exclusions.
- [ ] 2.3 Run the step 2a suite in the standalone child against freshly installed framework artifacts without sibling checkouts.
- [ ] 2.4 Compare standalone module coverage, test outcomes and packaged assets with the passing baseline and investigate differences.

## 3. Establish ownership and documentation

- [ ] 3.1 Inventory viewer specifications, mixed contracts, supporting files, plans and archived evidence by owner.
- [ ] 3.2 Establish the child OpenSpec tree and migrate viewer-owned material with corrected paths and a source-to-destination index.
- [ ] 3.3 Verify single ownership, retained GraphQL contracts and historical references across both repositories.
- [ ] 3.4 Adapt both Antora playbooks and navigation to the pinned viewer and check core-only documentation dependencies.

## 4. Integrate the published revision

- [ ] 4.1 Check for intervening source changes and verify the reviewed child revision is retrievable from a fresh public clone.
- [ ] 4.2 Replace the tracked directory with the pinned direct HTTPS submodule and update contributor guidance.
- [ ] 4.3 Verify clean default and module-all core builds without the viewer and check missing-checkout diagnostics.
- [ ] 4.4 Initialise only the viewer, compare its SHA with the pin and verify profile, marker and combined selection.
- [ ] 4.5 Repeat the baseline against the integrated pin, compare coverage and results, confirm application-level HTMX opt-in and check the pinned documentation build.
