# Independent review of prepare-webcomponents-for-m3

Reviewed core `505b0f8d252..0941e9bc28b`, including proposal `78504c13efb`, implementation, requirements and manual checks.
Related ranges were viewer `e80cc393..156aa93`, causeway-antora `97d687b..5a9340f` and causeway-workspace `e41df06..a697ba9`.
The review began with clean working trees.
The initial review at `f4d86321ba2` found two regressions.
Both were resolved in the refreshed review.

## Regressions introduced by this change

### P1 Include the required Vue shell in the minimal application

Viewer `8d8afea` at `adoc/modules/ROOT/pages/vue/getting-started.adoc:63` recommended a minimal application with a router outlet.
The prior instructions referred readers to the complete sample.
A bare outlet leaves the client request in `vue/src/components/HomePage.vue:39-46` unanswered, so the page cannot load the application entry.
The plugin in `vue/src/plugin.ts:33-36` only provides the runtime.
The shell binding at lines 58–66 installs the semantic event bridge.
Include the application shell from `vue/README.adoc:63-95` or explicitly require it before mounting.
Exercise the documented shell against a real object because the Petclinic application already supplies its own shell.

**Resolved** in viewer `156aa93`, selected by core `1965b24c85c`.
The guide at lines 63–121 now includes the required client, shell binding, route landmarks and result outlet.
I matched the rehearsed App.vue and main.ts to the guide verbatim and inspected the passing MT-4 Chromium test.
It rendered Mary Smith, invoked No Owners, checked GraphQL traffic and observed the shell result without browser errors.

### P2 Reset the viewer alongside the framework

Workspace `b3d8f05` at `procedures/release/procedure.yaml:166` newly versioned the viewer POMs and npm package.
The previously sufficient reset instructions at line 250 still named only the framework and BOM.
Following those instructions leaves a release viewer in the development checkout and contradicts core `antora/components/comguide/modules/ROOT/pages/cutting-a-release.adoc:529-540`.
Mirror the combined Maven and npm reset and require the viewer commits to be available before publishing the corresponding framework references at line 264.
Test both transitions in the release checklist.

**Resolved** in workspace `a697ba9` and core `1965b24c85c`.
The checklist at lines 250 and 264 now resets both viewer versions and requires both viewer revisions to be retrievable before the core branch and tag are published.
I verified the new assertions in `tests/test_release.py:79-93` against the passing procedure test results and inspected the Maven logs for both version transitions.

No regressions remain open.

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
