# Independent review of prepare-webcomponents-for-m3

Reviewed core `505b0f8d252..f4d86321ba2`, including proposal `78504c13efb`, implementation, requirements and manual checks.
Related ranges were viewer `e80cc393..8d8afea`, causeway-antora `97d687b..5a9340f` and causeway-workspace `e41df06..b3d8f05`.
The review began with clean working trees.

## Regressions introduced by this change

### P1 Include the required Vue shell in the minimal application

Viewer `adoc/modules/ROOT/pages/vue/getting-started.adoc:63` now recommends a minimal application with a router outlet.
The prior instructions referred readers to the complete sample.
A bare outlet leaves the client request in `vue/src/components/HomePage.vue:39-46` unanswered, so the page cannot load the application entry.
The plugin in `vue/src/plugin.ts:33-36` only provides the runtime.
The shell binding at lines 58–66 installs the semantic event bridge.
Include the application shell from `vue/README.adoc:63-95` or explicitly require it before mounting.
Exercise the documented shell against a real object because the Petclinic application already supplies its own shell.

### P2 Reset the viewer alongside the framework

Workspace `procedures/release/procedure.yaml:166` newly versions the viewer POMs and npm package.
The previously sufficient reset instructions at line 250 still name only the framework and BOM.
Following those instructions leaves a release viewer in the development checkout and contradicts core `antora/components/comguide/modules/ROOT/pages/cutting-a-release.adoc:529-540`.
Mirror the combined Maven and npm reset and require the viewer commits to be available before publishing the corresponding framework references at line 264.
Test both transitions in the release checklist.

## Pre-existing defects

### P3 Restore the missing generated reference targets

Core `antora/components/refguide/modules/applib-svc/partials/module-nav.adoc:32,43-44` references missing GridLoaderService and interaction layer pages.
The unchanged baseline and all four previews report the same 79 unresolved references.
Restore or retarget those pages separately.
None of the missing targets belong to this change.

## Verification and open questions

Ran strict change validation, `git diff --check` against the framework baseline, the Python BOM inventory and the Antora header test.
Checked the bundle checksum and reran the link checks on both playbooks with both component selections and on regenerated documentation.
The tested links resolved and no new unresolved targets appeared.
Inspected the five external Maven resolution logs, candidate model validation and both browser test results.
The Maven and Chromium executions were supplied rehearsal evidence.
Actual publication, fresh candidate consumption and remote bundle verification remain deferred by agreement.
The viewer commit must be made publicly retrievable before publishing the framework gitlink.
No additional requirement gaps identified.
