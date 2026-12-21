# Viewer build checks

Use fresh local clones of the implementation revision, Maven 3.9.13 on JDK 21, Node 26, npm 11 and headless Chromium.
Follow the [viewer commands](../../../../viewers/webcomponents/README.adoc) from the repository root.
Allow dependency downloads and local HTTP ports.
The embedded Petclinic and HTML samples provide the data and start their own servers.
Keep the same isolated Maven repository for each sequence and discard the disposable clones and caches afterwards.

## MT-1 — Validate the Vue entry point before packaging

[Clean viewer reactor verification](specs/webcomponents-build-baseline/spec.md#requirement-clean-viewer-reactor-verification) covers the Vue validation change.

**Given** an empty Maven repository and no local profile marker.

**When** running the first viewer validation command, then renaming `viewers/webcomponents/sample-vue-petclinic/src/main/resources/static/vue/index.html` temporarily and repeating validation.

**Then** the first run selects 176 projects and succeeds without an installed Petclinic domain.
The second fails with a missing entry point diagnostic and regeneration instructions.
Restore the file before continuing.

Result:

## MT-2 — Exercise sample contracts and packaged assets

[Clean viewer reactor verification](specs/webcomponents-build-baseline/spec.md#requirement-clean-viewer-reactor-verification) covers the HTMX mapper, redirect, hidden property, session migration and GraphQL default changes.

**Given** the validated checkout from MT-1.

**When** installing supplemental-model and running clean verification as documented.

**Then** all eleven viewer projects succeed.
Check the Node summaries and compare packaged assets with [the verification record](verification.md).
Check Surefire for PetClinicHtmxApplication_IntegTest, SampleHtmlApplication_IntegTest and both SecmanHttpSecurityTest classes.
Mary Smith has no default pet and the GraphQL response contains no errors.
Unauthenticated Wicket navigation resolves to sign-in.
The sample-1 secret is hidden and a direct read fails.
Login rotates the existing session ID and restores the deep link.

Result:

## MT-3 — Reproduce browser acceptance

[Reproducible evidence before extraction](specs/webcomponents-build-baseline/spec.md#requirement-reproducible-evidence-before-extraction) covers the HTMX layout and interaction checks.

**Given** a second clean checkout at the same SHA after repeating MT-1 and MT-2.

**When** running all three Petclinic acceptance commands in the viewer guide.

**Then** both ordinary and secured HTMX and Vue suites execute without failures or skips.
Check that Eduardo Rodriguez has eight visits on the first page and three on the next.
Mary Smith can open and move the Book Visit dialog and select a pet.
Compare the revision, module list, totals and assets with the verification record.
Keep extraction blocked on a mismatch or incomplete run.

Result:

## MT-4 — Check default selection

[Clean viewer reactor verification](specs/webcomponents-build-baseline/spec.md#requirement-clean-viewer-reactor-verification) preserves core isolation.

**Given** a checkout without `.build/viewer-webcomponents`.

**When** running `mvn validate` and `python3 scripts/ci/check-optional-modules.py`.

**Then** default validation includes 165 projects with no webcomponents modules and the optional selection checks pass.

Result:
