# Update routing evidence

On 2026-12-22 the Causeway main tree at 758ef25c3ac contained 195 tracked pom.xml files including two archived OpenSpec fixtures.
Use `git ls-files '*pom.xml'` to reproduce the inventory without descending into submodules.
The root reactor, supplemental-model bootstrap and Antora build are separate entry points.
The BOM owns the Spring Boot parent and managed versions, parent/pom.xml owns build plugin versions and viewer modules consume these settings.
The workflows ci-build-artifacts-push-maven, ci-build-site-no-push and ci-v4-verify reference checkout, setup-java, cache, setup-maven and CodeQL actions.

The weekly root Maven job targets main with a limit of 50 and labels dependencies and Spring Boot 4.x.
The weekly Actions job also targets main.
The last inspected successful root jobs for [Maven](https://github.com/apache/causeway/actions/runs/50744791688) and [Actions](https://github.com/apache/causeway/actions/runs/50216459588) predate extraction.
Examples include [Spring Boot](https://github.com/apache/causeway/pull/3989) and [setup-java](https://github.com/apache/causeway/pull/3741).
Post-extraction discovery still needs confirmation from the next scheduled jobs.
The [npm run](https://github.com/apache/causeway/actions/runs/50994333093) at 758ef25c3ac used the recreate command for an existing update.
[PR 3988](https://github.com/apache/causeway/pull/3988) remained open at inspection.
Review outstanding legacy PRs before closing them and confirm replacements in the viewer queue.

GitHub reported main as default with auto-merge available and push access without administration rights.
The alert and automated security fix endpoints each returned 404, Actions workflow permissions returned 403 and repository metadata did not expose security settings.
The .asf.yaml examples are commented out.
Ask ASF administrators to confirm vulnerability alerts and automated security PRs separately.
Both remain unknown.

The disposable combined checkout used Causeway e5e0ffe9cb7 and staged viewer 02207b5 in place of c081e90.
All 176 projects passed `mvn -B -ntp -T4 -Pviewer-webcomponents clean verify` with JDK 21 and the Maven cache bootstrapped from core 758ef25c3ac.
The actual Causeway worktree still records c081e90.
Verification after hosted dependency and baseline merges remains outstanding.

## Hosted comparison on 2026-12-22

[Viewer Dependabot PR #5](https://github.com/apache/causeway-viewer-webcomponents/pull/5) targeted apache/causeway-viewer-webcomponents main.
It proposed actions/setup-node v6 to v7 in .github/workflows/compatibility.yml and .github/workflows/verify.yml.
[PR verification passed](https://github.com/apache/causeway-viewer-webcomponents/actions/runs/51014983097).
The change was confined to viewer workflows.

In apache/causeway the successful root Maven job on 21 December looked up spring-boot-starter-parent and the Actions job on 18 December looked up actions/setup-java.
The linked core PRs above targeted main and edited bom/pom.xml and the three core workflow files respectively.
GitHub reported six dynamic runs since extraction at the time of this check, none for Maven or Actions.
Repeat the discovery check after both weekly jobs run on the extracted layout.

The [viewer compatibility build](https://github.com/apache/causeway-viewer-webcomponents/actions/runs/51014381519) opened [baseline PR #17](https://github.com/apache/causeway-viewer-webcomponents/pull/17).
Its [PR run](https://github.com/apache/causeway-viewer-webcomponents/actions/runs/51022316293) required approval.
Only the viewer implementation PR had merged when checked.
Causeway main still pinned c081e90.
Repeat the gitlink comparison after a dependency PR and a baseline PR merge.

## Accepted verification for archive

On 2026-12-22 the maintainer accepted the following evidence for tasks 1.2 and 3.2.
The checks below supersede the earlier recommendations to wait for hosted runs and merges.

### Task 1.2 — Core discovery

In a fresh Causeway checkout without an initialised viewer, the two active Dependabot entries selected the repository root on main weekly for Maven and GitHub Actions.
The Maven limit remained 50 with the dependencies and Spring Boot 4.x labels.
The checkout contained 195 tracked POMs including the two archived fixtures and all three core workflow files.
The Dependabot configuration and core POMs were unchanged across extraction.
All three [Causeway PR checks](https://github.com/apache/causeway/pull/3993/checks) passed at 722d049c2f4.
The prior successful core jobs, unchanged inputs and independent viewer discovery support acceptance.
CI verifies the build and does not demonstrate hosted Dependabot discovery.
Monitor the next weekly core Maven and Actions jobs routinely because neither had run since extraction at archive time.

### Task 3.2 — Independent pins

In a disposable clone at 55b76e0b6f3, initialise the viewer and fetch each GitHub test merge ref inside the submodule.
For viewer PRs 5 and 17, checking out refs/pull/5/merge (6a2e588) and refs/pull/17/merge (10cc9f6) left both the parent HEAD and index gitlinks at c081e90.
These were simulated merge results for the dependency and baseline updates respectively.
Neither PR had merged upstream.
Causeway main also retained c081e90 after the viewer implementation merge.
Together with the 176-project candidate build above, this verifies independent child movement and deliberate parent integration.
