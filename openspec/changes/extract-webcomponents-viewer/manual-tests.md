# Extraction checks

Use JDK 21, Maven 3.9.13, Node 26, npm 11, Playwright Chromium and Git with git-filter-repo.
Use disposable clones and isolated Maven caches, local HTTP ports and the embedded H2 Petclinic fixtures.
Discard temporary checkouts and caches when finished.
Keep published history intact.
The [extraction record](extraction.md) contains versions, commands and expected counts.

## MT-1 — Traceable extraction

[Traceable extraction](specs/webcomponents-repository-integration/spec.md#requirement-traceable-extraction) covers the history import.

**Given** the recorded source SHA with a passing [baseline](../archive/2026-12-21-restore-webcomponents-build-health/verification.md).

**When** replaying the filter in the extraction record and checking the child tree and [commit map](commit-map.txt).

**Then** the root tree matches the source subtree and all 137 mappings retain the original author identity and timestamp.
Trace the three representative paths before checking adaptations.

Result:

## MT-2 — Independent builds

[Independent and integrated builds](specs/webcomponents-repository-integration/spec.md#requirement-independent-and-integrated-builds) covers the Maven, launcher and namespace changes.

**Given** a standalone viewer and a separate checkout of the framework revision in the viewer’s .github/framework-revision file.

**When** running `bash .github/verify.sh "$CAUSEWAY" "$repo"` with absolute paths from the child root, followed by both sample test scripts with `-Dmaven.repo.local="$repo"`.

**Then** the build identifies both SHAs, installs core independently and verifies all eleven viewer projects.
Compare Java, Node, assets and all four browser classes against the baseline.
Run `node --test foundation/test/element-prefix.test.mjs` with and without CAUSEWAY_ROOT to exercise both audit scopes.

Result:

## MT-3 — Documentation and ownership

[Distributed specification and documentation ownership](specs/webcomponents-repository-integration/spec.md#requirement-distributed-specification-and-documentation-ownership) covers the Antora and specification changes.

**Given** the [migration index](ownership.md) and the framework checkout.

**When** running `bash scripts/ci/check-viewer-docs.sh`, following the archive references and validating each repository with `openspec validate --specs --strict`.

**Then** the generated playbooks omit absent content and reject the wrong child HEAD.
Check that the integrated site renders both viewer guides and that every migrated requirement has one live owner after cutover (*unverified*).

Result:

## MT-4 — Publication controls

[Safe publication and verification](specs/webcomponents-repository-integration/spec.md#requirement-safe-publication-and-verification) covers publication and child CI.

**Given** the source and destination refs recorded for rehearsal.

**When** comparing current refs with `git ls-remote` and inspecting the viewer CI output.

**Then** reconcile changed refs before publishing, repeat checks for a changed source and never overwrite existing history.
Verify both SHAs in hosted CI (*unverified*).

Result:

## MT-5 — Parent pin and opt-in

[Reachable pinned viewer](specs/webcomponents-repository-integration/spec.md#requirement-reachable-pinned-viewer) and [application opt-in](specs/generic-htmx-web-component-viewer/spec.md) cover the parent checkout (*unverified*).

**Given** a clean checkout of the parent cutover without recursive initialisation.

**When** verifying core with and without `-Dmodule-all`, selecting the missing viewer, then running `git submodule update --init -- viewers/webcomponents` and repeating the baseline with profile and marker activation.

**Then** core succeeds independently, missing selection diagnoses the viewer path and the child HEAD matches `git rev-parse HEAD:viewers/webcomponents`.
Each viewer module appears once with either or both activation methods.
Applications without the HTMX configuration import remain unaffected.
Remove the local marker after testing.

Result:

## MT-6 — Browser setup and asset recovery

[Standalone viewer verification](specs/webcomponents-repository-integration/spec.md#scenario-standalone-viewer-verification) covers the installer and missing-file guidance.

**Given** a disposable viewer checkout with only framework artifacts installed in the isolated Maven cache.

**When** running `./sample-htmx-petclinic/test.sh --install-browser -Dmaven.repo.local="$repo"` and then the equivalent Vue script, temporarily moving sample-vue-petclinic/src/main/resources/static/vue/index.html aside and running validation.

**Then** both installers resolve the Playwright classpath without installing the shared domain.
All four browser suites execute.
Validation identifies the missing file and describes recovery before Maven validation.
Restore index.html and repeat test compilation successfully.

Result:
