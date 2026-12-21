# Independent integrated review of extract-webcomponents-viewer

I reviewed Causeway from `f1ebab1e02c` through `538de7158f0`, including proposal `d1019744825`, and the viewer from filtered tip `24ab96bf3a6` through `c081e90`.
Both worktrees were clean before this report.
This final review includes the standalone implementation, follow-up fixes and parent cutover.
It uses the pinned submodule for the final child revision.

## Regressions introduced by this change

No findings in the reviewed scope.

## Pre-existing defects

### P2 — Run browser installation without requiring installed sample artifacts

**Resolved in `26a3050`.**
Both launchers now build the sample test classpath with reactor prerequisites and invoke the Playwright CLI directly.
The two installer runs passed all 22 browser cases and 18 application checks.

Original finding at `9b04182` follows.

Viewer `sample-htmx-petclinic/test.sh:32-40` and `sample-vue-petclinic/test.sh:32-40` run the Playwright installer through an isolated sample POM after a reactor install.
Both sample POMs require the shared domain at line 52, but `sample-petclinic-domain/pom.xml:37` skips installation.
A fresh Maven cache containing only framework dependencies therefore cannot resolve the domain for that isolated test compilation.
The HTMX installer also selects only HTMX and its prerequisites for installation.
The same split invocation and skip flag exist at `24ab96bf3a6`.
Use a sample-scoped installer execution in the reactor with prerequisites and test both launchers against a cache without installed viewer artifacts.
The ordinary browser commands passed with Chromium present.

### P3 — Correct the Vue asset recovery instructions

**Resolved in `70cbb51`.**
The missing-file diagnostic now directs users to restore the tracked entry point or build the frontend before Maven validation.
The Vue README documents both alternatives.

Original finding at `9b04182` follows.

Viewer `sample-vue-petclinic/pom.xml:129` still suggests regenerating a missing entry point with a profile bound at line 211 to generate-resources.
Validation fails before that execution can run.
The POM is unchanged from the filtered baseline and step 2a recorded the same issue.
Document restoring the tracked file or building the frontend directly first.

## Verification and open questions

I confirmed identical Git tree IDs for the initial import and the source subtree.
All 137 mapped commits matched author names, emails and timestamps, including all 132 revisions in the source path log.
I compared requirement headings across all 16 transferred capabilities and checked the archive links against the original paths.
The HTMX reactor clause becomes an application opt-in requirement in the viewer.
The 53 parent and 16 child capability names are disjoint and together account for all 69 original capabilities.
The old HTMX removal delta is already satisfied by the transfer and archive must keep that capability absent in Causeway.

Strict OpenSpec validation passed for the active change and all 16 child specifications.
Git diff whitespace and staged checks passed in both repositories.
I inspected the Maven, Node, browser and local CI logs without rerunning the builds.
The framework run reported 3,240 Java cases with 74 skips.
Standalone verification reported 134 Java cases and 413 Node cases without skips.
The successful baseline rerun and standalone launchers each recorded 22 passing browser cases.
For the follow-up I checked MT-6, ran Bash syntax checks on both launchers and inspected install-htmx.log, install-vue.log, negative.log and restore.log.
The deliberate validation failure reported the new recovery instructions and test compilation succeeded after restoration.
I did not rerun the installers or regenerate Vue assets.
The installer evidence used existing Chromium and does not cover a fresh browser download.

### Final integrated checks

The public HTTPS origin of the checked-out submodule matches .gitmodules.
I verified the child HEAD matches the mode 160000 entry at `c081e904a4f697d5188e88d4d9c9276ffe0e0e35` and the fetched origin/main contains that commit.
The final child change restores the relative parent lookup for combined Maven model discovery.
The empty path in the initial standalone evidence describes the earlier rehearsal.
The corrected standalone run passed all 134 Java and 413 Node cases.

I reran strict change validation, Git whitespace checks and the synthetic playbook tests.
I inspected the public checkout logs, including the passing 53 and 16 specification validations.
The core-only default and module-all runs passed 165 and 186 projects.
Profile and marker each selected 176 projects and combined activation with module-all selected 197.
Public verification matched the 3,240 Java cases, 74 non-viewer skips and 413 Node passes.
I checked the application opt-in evidence, deliberate Git pin mismatch and the integrated browser results.
The unmodified HTMX repeat and both Vue runs passed all 40 selected cases.
The first integrated HTMX run saw late requests after deletion and remains a repeatability risk.

The three Antora logs contain identical message counts by diagnostic text, with 75 errors and 18 warnings in each.
Those diagnostics also occur without the viewer.
I did not rerun the full Maven, Chromium or rendered-site builds or independently check hosted CI for the final viewer revision.
No unmet requirements found in the integrated scope.
Both previously reported defects are resolved.
