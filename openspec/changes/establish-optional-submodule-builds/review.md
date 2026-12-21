# Independent review of establish-optional-submodule-builds

Reviewed all five commits from baseline `82b36b1a8df` (parent of proposal `75bcbe89d7a`) through `15200c8e188`.
The worktree and index were clean before this report.

## Regressions introduced by this change

No findings.
The new profile in `pom.xml:115-126` contributes one module through either activation path and leaves the baseline essential and module-all selections intact.
The guide distinguishes the current tracked directory from future Git links.

## Pre-existing defects

### P2 — Reconcile HTMX sample tests with the available Jackson API

`viewers/webcomponents/sample-htmx-petclinic/src/test/java/org/apache/causeway/viewer/webcomponents/sample/htmx/petclinic/PetClinicHtmxApplication_IntegTest.java:29-30` already imported Jackson 2 at the baseline.
Neither the viewer sources nor their dependency declarations changed.
The implementer's test compilation reached these imports and failed because the corresponding classes were absent.
The baseline had excluded this viewer from the default reactor and explicitly noted a compatibility problem at `pom.xml:100`.
The new opt-in build exposes the issue, while ordinary core builds continue to exclude it.
During step 2, update the test to the supported mapper API or supply the appropriate test dependency and repeat test compilation with the viewer selected.

## Verification and open questions

No unmet selection or documentation requirements found.
I checked the baseline diff, prior viewer and ReferenceApp specifications, the selection script, all change artifacts and the guide.
Strict OpenSpec validation, Git diff whitespace checks and the marker ignore check passed.
I reviewed the reported Maven results without rerunning the builds.
The exact baseline did not expose this profile, so the HTMX attribution rests on unchanged sources and dependencies, without a separate baseline build.
The Vue validation failure involves the existing shared-domain dependency and validate-phase execution in `viewers/webcomponents/sample-vue-petclinic/pom.xml:52,122`.
Whether a clean package build also fails there remains unverified.
Live submodule operations await the planned repository migrations.
