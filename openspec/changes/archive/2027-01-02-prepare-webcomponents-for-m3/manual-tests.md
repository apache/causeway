# CAUSEWAY-4056 manual verification

Use JDK 21, Maven 3.9.13, Node 26, npm 11 and Chromium with Playwright.
Use temporary checkouts, Maven repositories and application directories.
Discard them after testing.
Petclinic uses in-memory H2 and the browser tests start their own local servers.

## MT-1 Complete viewer dependency management

**Given** a core checkout without the optional viewer, install the supplemental model and run `mvn -pl bom -am verify`.
Initialise the pinned viewer with `git submodule update --init -- viewers/webcomponents`.

**When** you run `python3 scripts/ci/check-viewer-bom.py` and `mvn -Pviewer-webcomponents -DskipTests install` with an isolated Maven repository, populate it with Maven Dependency Plugin 3.11.0 and run `python3 scripts/ci/check-viewer-bom.py --repo "$repo"`.
Repeat with the foundation JAR temporarily moved outside the repository.

**Then** core builds independently, five versionless dependencies resolve and both security integrations bring in the framework extension.
Only the last run fails.

Result:

## MT-2 Reproducible viewer distribution

**Given** a disposable release checkout, follow the version commands in the release guide with `CAUSEWAYSNAPSHOT=4.0.0-SNAPSHOT` and `CAUSEWAYREL=4.0.0-M3`.

**When** you run `mvn -Pviewer-webcomponents validate`, inspect the viewer POMs, the workspace candidate deployment instructions and the Vue package version.
Follow the Vue guide to build, pack and install the package into an independent Vite frontend.

**Then** the framework, viewer and npm package versions agree, the supplemental model stays at 1.0 and deployment selects the optional viewer.
The frontend compiles without a sibling package.

Result:

## MT-3 Reproducible viewer distribution in a browser

**Given** staged artifacts, copy each Petclinic sample outside the reactor with the shared domain sources and resources in its own source tree.
Replace the sample domain dependency with those sources, inherit the staged Causeway parent with an empty relative path and remove explicit viewer dependency versions.
For Vue use the tarball in place of the sibling dependency, generate a fresh frontend lockfile and run `npm run build`.

**When** you run the following in the respective application roots, use the isolated repository from MT-1.

```sh
mvn -o -Dmaven.repo.local="$repo" -Pplaywright -Dtest=PetClinicHtmxPlaywrightTest#actionPromptStylesRenderRestoreAndInvoke test
mvn -o -Dmaven.repo.local="$repo" -Pplaywright-vue -Dtest=PetClinicVuePlaywrightTest#exactPetclinicPagesMatchTheHtmxSemanticComposition test
```

**Then** each test opens Mary Smith (`petclinic.PetOwner/s_owner-mary`) and exercises an action.
Check the HTMX prompt and Vue No Owners result, with one passing test per host.

Result:

## MT-4 Reproducible viewer distribution with the minimal Vue shell

**Given** the isolated Vue backend from MT-3, use the exact Vite configuration, styles, App.vue and main.ts from the Vue getting-started guide in a fresh frontend with the packed viewer installed.

**When** you build it, serve its output under `/vue/` in place of the Petclinic frontend and open `/vue/object/petclinic.PetOwner/s_owner-mary` in Chromium, invoke No Owners.

**Then** the generic object page shows Mary, the browser sends the noOwners request to GraphQL and the shell result becomes visible without a browser error.

Result:

## MT-5 Discoverable integrated viewer guides and viewer reference coverage

**Given** the rebuilt causeway-antora bundle, run `node test-header.js` in that repository and `bash scripts/ci/check-viewer-docs.sh` in core.
Use a normal clone for Antora and point temporary copies of both playbooks at the local bundle.
For the core-only variant remove the optional source block and the `with-webcomponents` attribute.

**When** you run `antora --redirect-facility static --stacktrace` with each playbook at the root, open the documentation home, Components, deployment options, Maven dependencies, M3 notes, reference and configuration indexes.
Repeat navigation from a nested page.

**Then** HTMX and Vue lead to separate installation guides only in the integrated build.
Follow the reference links to host settings, both security guides and the Java API.
SecMan Spring Authentication, Wicket, GraphQL and REST remain reachable in both builds.

Result:

## Local rehearsal evidence

The framework implementation at `1965b24c85c` selects viewer `156aa93`.
Workspace `a697ba9` updates the release instructions.
The Antora bundle at `5a9340f` has SHA-256 `1b1fd86028cb704ae26fa8dbc7b2a7c40f3a98f609ee2e0e10e47acb41364e42`.
The remote baseline was `d6811a9d7832ad23c325dbfb8837f8d83b2983e9b73081a3f79da2d1b27faecf` and lacked all three new links.

Five isolated Maven consumers passed using locally built 4.0.0-SNAPSHOT artifacts and cached third-party dependencies.
A missing foundation JAR failed resolution.
Both browser checks passed with independent copies of the Petclinic applications and the Vue frontend built from the snapshot tarball.
The corrected minimal Vue shell also passed MT-4 in headless Chromium against the independent backend.
A separate disposable version rehearsal validated all five modules at 4.0.0-M3.
The four local site variants passed navigation checks with remote diagram fetching disabled.
The unchanged baseline also emitted the same 79 unresolved references.
The local project documentation generator reported three unrelated Java parse errors and produced no viewer API pages, so the maintained API page sits outside generated output.
The integrated site retained its links after regeneration.

Actual candidate artifacts, a published replacement bundle and release-time browser results remain *unverified*.
See `openspec/planned-changes/web-component-viewer/m3-verification.md`.
