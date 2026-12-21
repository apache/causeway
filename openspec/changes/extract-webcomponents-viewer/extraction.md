# Viewer extraction record

## Source and history boundary

The selected source is the merge of [PR #3991](https://github.com/apache/causeway/pull/3991), `f1ebab1e02c5fea0dab6c8e031f59d61ef693366`.
Its viewers/webcomponents tree is `b5f76a6a203a5bcd60e95a9ac33040cc8c0fac8c` with 766 tracked files.
The public HTTPS viewer repository advertised no refs on 2026-12-21.
The framework clone is complete.

The directory history starts in `9c77302c9fd` with the GraphQL web component foundation.
Inspection of the parent tree and rename detection found no earlier viewer source directory or incoming rename.
Of 132 path commits, 131 are non-merges and one is a merge.
A name-only audit of the selected commits found 115 that also touch other paths.
Keep their viewer changes and authors while leaving the other paths in the parent.
The sole cross-boundary rename candidate detected with Git -M at `1aed44e7d3c` pairs the removed observation shell launcher with a Grafana datasource YAML file.
Their shared licence header explains the match.
The datasource does not belong in the viewer history.

Recheck the boundary from the Causeway root before replaying the import.

```sh
source_sha=f1ebab1e02c5fea0dab6c8e031f59d61ef693366
git rev-parse "$source_sha:viewers/webcomponents"
git log --reverse --oneline "$source_sha" -- viewers/webcomponents
git rev-list "$source_sha" -- viewers/webcomponents | git log --no-walk --stdin --name-status -M
git ls-remote https://github.com/apache/causeway-viewer-webcomponents.git
```

## Baseline at the merged source

Use the [step 2a procedure](../archive/2026-12-21-restore-webcomponents-build-health/verification.md) with JDK 21.0.10, Maven 3.9.13, Node 26.13.0 and npm 11.20.0.
A clean clone at the selected SHA validated all 176 projects before any Causeway artifacts were installed in the isolated cache.
After the supplemental model bootstrap, default validation selected 165 projects and the optional selection script passed all 12 cases.
Clean viewer verification passed 176 projects with 3,240 Java cases, 74 non-viewer skips and no failures or errors.
All 134 viewer Java cases passed, including the nine ordinary HTMX integration tests.
Foundation passed 398 Node tests and HTMX passed 15 without skips.
JAR inspection matched all six asset counts and their licence directories, both host bundles, foundation index.mjs and both hashed Vue entry point references recorded in step 2a.

The first HTMX acceptance attempt used an additional three-processor limit for four test classes.
Spring failed to register the SecMan ApplicationUser managed type during secured browser startup.
The ordinary disposable-owner scenario also failed on that attempt.
Repeating all four HTMX classes in a fresh checkout at the same SHA with the original step 2a processor settings passed all 24 cases, with no changes to the code or exclusions.
The two Vue commands passed 12 and four cases respectively.
The combined 22 browser cases and 18 application checks match the baseline without skips.

## Filter and comparison

Use git-filter-repo version `a40bce548d2c` with a fresh packed clone.
The local staging branch isolates the exact source from unrelated branches and tags.
Run in disposable directories outside the working tree.

```sh
work=$(mktemp -d)
git clone --no-tags --no-checkout . "$work/staging"
git -C "$work/staging" switch -C main "$source_sha"
git clone --no-local --no-tags --single-branch -b main "$work/staging" "$work/child"
git -C "$work/child" filter-repo --subdirectory-filter viewers/webcomponents
git -C "$work/child" rev-parse HEAD 'HEAD^{tree}'
awk 'NR == 1 || $2 !~ /^0+$/' "$work/child/.git/filter-repo/commit-map"
```

The initial child tip is `24ab96bf3a656f2b1e88ff1421644b0fa30aa251`.
The root tree equals the source subtree above, including modes and binary contents.
The [commit map](commit-map.txt) contains all 137 retained commits, including all 132 from the path log and additional ancestry retained by the filter.
All 137 author names, emails and author timestamps matched.
The full filter map has 31,310 source rows, including zero destinations for commits pruned as empty or redundant in the restricted history.
Only main remains, with no framework tags.

| Path or class | Causeway | Viewer |
| --- | --- | --- |
| foundation/src/graphql-client-element.mjs | 9c77302c9fd | 3a67d258b12 |
| CausewayModuleViewerWebcomponentsHtmx | d14caf2b4ac | 1bcc005acc5 |
| PetClinicHtmxApplication_IntegTest | ff74f8b558b | b0d2a7dee22 |

## Standalone build and dependency audit

The isolated cache received only supplemental-model before the source checks.
Installing the unselected framework at the recorded merge with `mvn -T 4 -DskipTests install` added no viewer JARs.
The child root uses an empty parent relativePath and resolves causeway-parent from the isolated cache.
All ten module POMs still inherit locally from the viewer aggregator.

The eleven effective POMs from `mvn help:effective-pom` retain group org.apache.causeway.viewer, the causeway-viewer-webcomponents artifact prefix and version 4.0.0-SNAPSHOT.
All direct intra-viewer dependencies resolve at that version.
The existing framework BOM manages the aggregator, foundation and HTMX.
Vue, security-secman, htmx-security-secman and vue-security-secman retain explicit version selection to avoid changing the BOM during extraction.
All four sample projects retain both installation and deployment exclusions.

The first standalone verification exposed two foundation tests that assumed the surrounding Causeway source layout.
The child now scans its own tree, including plans, and uses the framework checkout for additional audits when nested or when CAUSEWAY_ROOT is set.
The four namespace checks passed in both standalone and explicit framework modes.
Standalone validation, test compilation and clean verification passed for all 11 projects, with the same 134 Java and 413 Node passes, zero skips and the same asset counts and entry point references.
All 16 transferred specifications passed strict validation in the child.

The two executable sample test scripts ran from a separate clone at `a608901` with the isolated Maven cache.
HTMX passed nine ordinary and three secured application checks plus eleven ordinary and one secured browser cases.
Vue passed three application checks per configuration plus nine ordinary and one secured browser cases.
There were no skips, failures or errors in either launcher.

## Publication checkpoint

The first reviewed viewer revision was `9b041824f6cdeb123f11bc434b2777741971fae6`.
The CI script ran locally with the framework checkout at the recorded merge and the viewer source at `a608901` plus the workflow under test.
It reported both SHAs and passed supplemental model installation, unselected core installation, child validation and clean verification.
An intentional wrong framework revision was rejected before building.
The workflow YAML parsed locally before publication.

A second public ref check still found the source merge at main and no child refs.
Repeat that comparison immediately before initial publication.
The parent retained tracked files and live specifications until publication.
The synthetic Antora checks exercised both playbooks with an absent checkout, an exact gitlink and a mismatched HEAD.
The integrated documentation and ownership results are recorded below.

## Review follow-up

The viewer branch now ends at `26a30505037a13253f9737c0c106a6d718774a3c`.
Commit `70cbb51` corrects the Vue validation diagnostic.
Temporarily removing index.html in a disposable clone triggered that diagnostic and restoring it allowed test compilation to pass.
Commit `26a3050` resolves the installer classpath inside the reactor.
Both sample scripts with --install-browser passed using the isolated cache without any installed webcomponents JARs.
The Playwright CLI ran with a pre-existing Chromium installation.
The four suites again passed all 22 browser cases and 18 application checks.

## Parent integration checks

The initial publication was verified by a fresh public HTTPS clone at `26a30505037a13253f9737c0c106a6d718774a3c`.
It contains 143 commits including the import, adaptations and revision map.
With only supplemental-model bootstrapped, Maven 3.9.13 failed to resolve causeway-parent during combined project discovery.
Viewer commit `c081e904a4f697d5188e88d4d9c9276ffe0e0e35` restores the framework-relative path.
A standalone checkout with no relative parent still passed clean verification against the installed framework.

In an isolated checkout without the viewer, explicit selection failed with the expected missing POM path.
Default verification passed 165 projects (3,106 Java cases, 74 skips) and module-all clean verification passed 186 projects (3,579 cases, 105 skips).
The builds used Maven batch mode, four reactor threads, JDK 21 and an isolated repository.
Neither fetched viewer sources.

In a disposable parent with the corrected local gitlink, profile-only and marker-only validation each selected 176 projects.
Both selectors together with module-all selected 197.
Every selection contained the eleven viewer projects once.
Combined clean verification matched all 3,240 Java cases, 74 skips outside the viewer, 134 viewer Java passes and 413 Node passes.
The packaged bundles and Vue asset references matched step 2a.
A Spring context with the viewer on its classpath lacked htmxRouteCodec until the module configuration was imported.

The Antora verification playbook rendered both viewer guides and the navigation entry with the checkout present and omitted them when absent.
Both runs reported the same 75 errors and 18 warnings, including unresolved reference guide links.
No new diagnostic was introduced by the viewer.
A deliberate checkout of the earlier child SHA against the corrected gitlink failed with the expected mismatch before rendering.

The 16 viewer capabilities and 12 viewer drafts are now owned by the child.
The old full-project reactor requirement was retired during transfer and its removal delta is already satisfied.
During archive, keep the retired capability absent in Causeway.
The 53 remaining framework specifications include all nine rich-graphql capabilities.

The [first hosted viewer verification](https://github.com/apache/causeway-viewer-webcomponents/actions/runs/50876261052) passed on the initial published SHA.
Both Vue commands passed in the local combined rehearsal.
The first HTMX attempt received two late 404 responses for Peter McTavish’s grid and agreement after owner deletion.
The entire unmodified HTMX suite passed on repeat.
The three passing commands covered 22 Playwright and 18 application cases without skips.
The main Antora playbook also rendered navigation with the child detached at the corrected commit.
The viewer repository was fast-forwarded from the initial publication to [the corrected parent lookup](https://github.com/apache/causeway-viewer-webcomponents/commit/c081e904a4f697d5188e88d4d9c9276ffe0e0e35).
A fresh public HTTPS clone retrieved the corrected SHA and passed Git connectivity checks.
Causeway commit `d5a254bbc1b` records that SHA as a mode 160000 entry at viewers/webcomponents.

## Final checkout

A fresh parent clone started without viewer sources.
Running `git submodule update --init -- viewers/webcomponents` retrieved the exact recorded commit from the public repository.
Profile-only and marker-only validation selected 176 projects each.
Combining both with module-all selected 197.
Each selection contained the eleven viewer projects exactly once.
The browser and documentation rehearsal used the same viewer SHA and the same framework source, build files and playbooks as this checkout.
Only the root Git attributes, ignore rules and OpenSpec documents differed.
The Antora selection checks and strict validation of all 53 parent and 16 child specifications passed again.

A fresh `mvn -B -ntp -T 4 -fae -Pviewer-webcomponents clean verify` with the public submodule, isolated Maven cache and JDK 21 passed all 176 projects.
The totals again matched the source baseline of 3,240 Java cases with 74 non-viewer skips, all 134 viewer Java tests passed and all 413 Node tests passed.
The asset check found all six asset directories and licences, the foundation, HTMX and Vue modules and both hashed Vue sample assets.
