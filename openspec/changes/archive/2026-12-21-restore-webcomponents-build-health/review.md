# Independent review of restore-webcomponents-build-health

I reviewed all seven commits from baseline `3f25fd7a8aa` through `c3c84e52f90`.
The baseline is the parent of proposal `3e45890492c`.
The worktree and index were clean before this report.

## Regressions introduced by this change

No findings.
The GraphQL change in `viewers/graphql/model/src/main/java/org/apache/causeway/viewer/graphql/model/domain/rich/query/RichActionParamsParamDefault.java:60-71` retains the action visibility check while returning null for an absent parameter default.
The revised paging and action assertions match the existing template at `viewers/webcomponents/sample-htmx-petclinic/src/main/resources/META-INF/causeway/webcomponents/pages/petclinic.PetOwner.html:108-115`.

## Pre-existing defects

### P3 — Give a working recovery instruction for a missing Vue entry point

At `viewers/webcomponents/sample-vue-petclinic/pom.xml:129` the validation error recommends activating `-Pregenerate-vue-petclinic`.
If the entry point is absent, validation fails before Maven can reach the profile's generate-resources execution at line 211.
The baseline already had this ordering and message at lines 122, 127 and 208.
The required missing-file check works, but the suggested command alone cannot recover the file.
Direct contributors to restore the tracked entry point before regeneration, or run the frontend build directly and repeat validation.

The HTMX compilation defect reported in `openspec/changes/archive/2026-12-21-establish-optional-submodule-builds/review.md:11-18` is resolved.
The integration test now uses the supported mapper and all nine ordinary cases ran.

## Verification and open questions

No unmet new requirements found.
I compared the proposal, design, delta, tasks, manual tests, source changes and prior selection and viewer specifications.
Strict OpenSpec validation and Git diff whitespace checks passed.
I confirmed both test clones were at `77cf74bc6ee`, checked the isolated repository for installed Causeway JARs and inspected the validation, missing-file, optional selection, verification and browser logs.
The only installed Causeway JAR in the verification cache was supplemental-model.
I recalculated the Maven totals of 3,240 tests with 74 skips and no failures or errors, checked both Node summaries and confirmed all four Playwright classes passed 22 cases.
I also inspected the foundation and Vue Petclinic JAR entries.
I did not repeat the Maven or browser runs or run the regeneration profile.
Step 2b still needs passing evidence for its exact starting revision as recorded in `openspec/changes/restore-webcomponents-build-health/verification.md:109-111`.
