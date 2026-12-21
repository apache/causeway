# Viewer build verification

## Reproduction

The starting revision is 3e45890492cedd4129c8aff83b92b38fcbc66bc2 on CAUSEWAY-4087-viewer-build-health.
The working copy used for initial validation was a fresh local clone without a profile marker.
Maven 3.9.13 ran on Temurin 21.0.10, macOS aarch64, with Node 26.13.0 and npm 11.20.0.
A private Maven repository was seeded with cached dependencies excluding the entire org/apache/causeway tree.
Validation preceded any install or packaging.
The selected reactor contains 176 projects including the viewer aggregator, foundation, vue, htmx, security-secman, htmx-security-secman, vue-security-secman, sample-petclinic-domain, sample-html, sample-htmx-petclinic and sample-vue-petclinic.

The initial root validation failed in sample-vue-petclinic with unresolved reactor dependencies including sample-petclinic-domain.
The Antrun run goal requests test dependency resolution before it checks the entry point.
The replacement uses the existing Enforcer validation execution and requires only dependency collection.
Validation passed in a second checkout with all 176 projects.
Temporarily removing src/main/resources/static/vue/index.html from the disposable sample caused RequireFilesExist to report the missing assets and regeneration profile.

The focused HTMX build needs the supplemental-model artifact before processing remote resources.
After installing that one module, test compilation reproduced the two missing com.fasterxml.jackson.databind imports.
The GraphQL tests and sample-html use tools.jackson.databind.
After switching to that API the GraphQL assertions ran, but the redirect assertion expected a literal absolute path while Wicket sent a relative Location.
The test now resolves Location against the request URI and checks the exact destination.

The first full verification exposed failures in both SecMan login tests and the HTML fixture.
MockMvc now sends the existing session ID so the tests exercise session rotation.
The public query checks the hidden flag and a separate query checks the rejected read and null result.
All 21 tests in the two HTTP security classes and SampleHtmlApplication_IntegTest passed on rerun.

The first HTMX acceptance run exposed a GraphQL resolver returning a list when a single parameter default was absent.
The resolver now returns null for that case and retains the action visibility check.
Mary Smith has two pets and her booking query now verifies a null default without GraphQL errors.
The owner template explicitly pages visits by eight and associates Book Visit with that collection.
The browser test checks both pages, the current placement of actions, the generated toolbar group and its removal and restoration.
It waits for the form to finish preparing before moving it and for the owner collections to load before deleting Peter McTavish.

## Baseline procedure

The implementation revision is `77cf74bc6ee10c39735943f07723fc4e234d05d7`.
Use the [viewer build and acceptance commands](../../../../viewers/webcomponents/README.adoc#web-component-maven-lifecycle).
Both test checkouts came from that commit without a marker or build output.
The clean verification checkout used a fresh copy of the dependency cache excluding org/apache/causeway.
The browser checkout used a separate isolated cache with only supplemental-model installed from Causeway.
The browser runs used Playwright Java 1.63.0 and headless Chromium 153.0.8010.12 (build 1243).
All Maven commands used batch mode without transfer progress.

```sh
export JAVA_TOOL_OPTIONS=-XX:ActiveProcessorCount=4
mvn -B -ntp -Dmaven.repo.local="$repo" -Pviewer-webcomponents validate
mvn -B -ntp -Dmaven.repo.local="$repo" -f supplemental-model/pom.xml install
mvn -B -ntp -Dmaven.repo.local="$repo" -fae -T 4 -Pviewer-webcomponents clean verify
```

The browser runs used the three [acceptance commands](../../../../viewers/webcomponents/README.adoc#petclinic-browser-acceptance) with `-B -ntp -T 3` and no processor limit.
Each command builds the root and the corresponding sample with prerequisites.
The default control `mvn -B -ntp -Dmaven.repo.local="$repo" validate` selected 165 projects without webcomponents.
All 12 cases in `python3 scripts/ci/check-optional-modules.py` passed.

## Packaged frontend and Node checks

Foundation passed 398 Node tests and HTMX passed 15, with no failures or skips.
The foundation asset verification executions succeeded, including pdfjs-dist 5.0.375 (4,198,911 bytes).
After Spring Boot repackaging, inspection with Python zipfile confirmed these nonempty entries in the main JARs.

- Foundation contains index.mjs and six asset directories with accompanying licence files.
  Under META-INF/resources/causeway-webcomponents there are 196 pdfjs files, six vaadin-fields files and two files each for vaadin-reference, vaadin-actions, vaadin-grid and vaadin-menubar.
- HTMX contains META-INF/resources/causeway-htmx/causeway-htmx.mjs.
- Vue contains META-INF/resources/causeway-vue/causeway-vue.js.
- Vue Petclinic contains BOOT-INF/classes/static/vue/index.html and both references under assets, index-DVMunPjQ.js and index-C_F1zlC9.css.

## Clean verification results

Both validation and clean verification completed successfully across all 176 projects.
Summing the 61 Maven test summaries gives 3,240 tests, 3,166 passed, 74 skipped and no failures or errors.
All seven RichVisibility_IntegTest cases passed, including the hidden action parameter default.
The skips were outside webcomponents and included 25 context setup exclusions, 22 architecture checks disabled for Java support, 12 Eclipse exclusions and 15 other disabled or conditional cases.
No skip settings were added.
Use the per-module Maven summaries for reactor totals because not all executions leave separate XML reports.

All 11 webcomponents projects succeeded.
The viewer Surefire reports contain 134 passing tests without skips.

| Project | Java tests | Additional checks |
| --- | ---: | --- |
| Webcomponents aggregator | — | Selection |
| foundation | — | Node and packaged resources |
| vue | — | Vue distribution |
| htmx | 79 | Node and packaged resources |
| security-secman | 7 | |
| htmx-security-secman | 12 | Session migration |
| vue-security-secman | 12 | Session migration |
| sample-petclinic-domain | 2 | |
| sample-html | 7 | Hidden property reads |
| sample-htmx-petclinic | 12 | Nine ordinary and three secured |
| sample-vue-petclinic | 3 | Vue entry point and assets |

## Browser acceptance

All eight selected classes executed.
The three Maven commands passed with 22 Playwright cases and 18 application checks, no failures, errors or skips.
Application checks repeat some of the clean verification cases and are counted separately here.

| Selection | Application | Playwright |
| --- | ---: | ---: |
| HTMX | 9 | 11 |
| Secured HTMX | 3 | 1 |
| Vue | 3 | 9 |
| Secured Vue | 3 | 1 |

The evidence applies to the implementation SHA above.
After the independent merge, repeat the checks on the exact revision intended for step 2b before extracting any history.
A failure, unexpected skip, missing asset or different source revision keeps extraction on hold.
