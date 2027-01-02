# Verification for CAUSEWAY-4096

The current integration uses framework revision `0cf5fe8eaa6aa59bf8b478456a53f9f38b3baf6b`, viewer `e80cc3936b75b094ec7eb8f6f0302340dd6b3025` and parent pin `be0e424470e`.
Earlier verification and review entries retain the revisions tested at the time.
Make the framework extension reachable before the viewer revision, then make the viewer revision reachable before publishing the parent pin.
Preserve those commit IDs or update and retest the dependent pins.

## Initial verification

- Maven 3.9.13 ran with Java 21.0.10 and Node 26.13.0.
- The offline Maven repository used a copy of cached dependencies with all org.apache.causeway artifacts removed before installing the supplemental model.
- A framework checkout without viewer sources passed `mvn -DskipTests install` and the original standalone viewer at `c081e904` passed `test-compile` against that installation.
- An external consumer imported causeway-bom, declared the versionless extension dependency and compiled the module import with no viewer in the compile classpath.
- Combined `test-compile` passed for all 70 selected projects, including the extension, both host integrations and all samples with prerequisites.
- The nine framework bridge tests passed, including the explicit provider, erasure, serialization, precedence and classpath-only tests.
- The converter supplies one role per assignment.
  Existing SecMan refinement can append the same role again, so the refinement assertion checks effective membership.
- A standalone build outside the framework passed `mvn -pl htmx-security-secman,vue-security-secman,vue,sample-petclinic-domain -am verify` without the retired artifact.
- Both builds passed 398 foundation and 15 HTMX Node tests and 12 Java tests per SecMan host, including seven MockMvc tests each.
- Temporary Spring Boot tests with a mock servlet environment authenticated the real seeded account through the named provider and verified erased credentials and converted application and framework roles for both secured Petclinic applications.
- The Antora verification playbook used the local UI bundle with remote diagram retrieval disabled.
  Rendered SecMan setup and both host guides linked to the new page and its host links resolved.
  Comparing the same build at the original pins produced identical diagnostics, including 75 errors and 18 warnings.
- The optional-viewer documentation script and strict validation of the framework change and both viewer authentication specs passed.

## Initial sandbox limitations

Standalone `clean verify` and combined `verify` with fail-at-end reached all three web samples.
Tomcat failed to bind sockets with `java.net.SocketException: Operation not permitted`.
The combined run passed 67 of 70 projects.
Both secured application and Playwright selections in MT-4 failed at server startup before live browser interaction.
The mock servlet checks do not establish live browser compatibility.

## Follow-up after independent review

At `c3275c156c1` the framework excludes the transitive Spring Boot security starter and makes its own starter dependency optional.
Existing HTMX and Vue hosts supply the starter explicitly.
The rebased viewer CI pin includes the corrected dependency graph.

A temporary ordinary Vue Petclinic mock servlet test with only the extra extension dependency reproduced the unintended filter chain before the fix and passed afterwards.
The permanent `SecmanAuthenticationOptInTest` passed in regressiontests/bootstrapping.
The external BOM consumer compiled again without spring-boot-starter-security.
All nine bridge tests, 24 host security tests and both secured application mock servlet checks passed with the corrected dependency graph.
The final scoped verify passed the bridge and bootstrapping suites with one existing skip in SpringServiceProvisioningTest.

## First full-access run

This run used the framework baseline `62fe460da91` and viewer baseline `de47a3d`.
The framework and viewer branches are both named `CAUSEWAY-4096-secman-spring`.
The viewer verification script used a separate checkout at its recorded framework revision and a Maven repository seeded with third-party dependencies only.
The external BOM consumer compiled again against that installation.

Antora rejected the linked worktree as a local content source.
The verification playbook ran from a regular clone with the pinned viewer, local UI and remote diagram retrieval disabled.
The generated SecMan, HTMX and Vue links resolved in both directions and the 75 errors and 18 warnings matched the unchanged baseline exactly.

- The viewer CI script passed supplemental model installation, core installation, standalone validation and standalone clean verification across all ten viewer projects.
- The framework bootstrapping verification passed again, including the opt-in test, with one unrelated skip in SpringServiceProvisioningTest.
- All six secured Petclinic integration tests and both secured Chromium journeys passed without skips.
  The tests exercised login failures, session migration, protected deep links, authorized GraphQL mutations, CSRF checks, expiry and logout.
- The combined 70-project verify passed with nine bridge tests, 24 SecMan host tests, 413 Node tests and live integration coverage of all three samples.
- Both ordinary browser selections passed.
  The first HTMX run reported two HTTP 404 responses for owner resources during the disposable owner deletion test.
  The complete HTMX selection passed on rerun without source changes.

## Rebase onto the primer documentation merge

The final framework baseline is `a4dea92d584` and the viewer baseline remains `de47a3d`.
The viewer references the framework commit containing the opt-in correction, before the framework updates its viewer pin.
The verification playbook produced the same 79 errors and 18 warnings as the new framework baseline.
Links between the generated setup, authentication, HTMX and Vue pages resolved in both directions.

The final run passed all of the following checks using Maven 3.9.13 and JDK 21.

- Viewer CI `bash .github/verify.sh "$CAUSEWAY" "$repo"` installed the pinned framework and passed standalone validation and clean verification.
- The external BOM consumer compiled with the versionless extension dependency.
- The combined `-Pviewer-webcomponents` reactor passed `test-compile` and `verify` across 70 projects, including nine bridge tests, 24 host security tests and 413 Node tests.
- The scoped `-Dmodule-all` bootstrapping verification passed across 78 projects, including the opt-in regression test, with one existing SpringServiceProvisioningTest skip.
- Separate secured and ordinary Petclinic runs passed all 18 integration tests and 22 Chromium tests without skips.
  The ordinary HTMX deletion test passed again.

Maven reported duplicate wicket-tester declarations already present on the framework baseline.
The combined build also emitted a profile activation warning despite including and verifying the complete ten-project viewer reactor.

## Follow-up to PR 4030

The viewer passed `mvn -pl htmx-security-secman,vue-security-secman -am test-compile` and the corresponding `verify` run against the unchanged framework CI pin.
All 32 host security tests passed, including the four generic failure cases for each host.
The secured Petclinic selections passed six integration tests and two Chromium tests without skips.
The generated SecMan guide displayed both provider exception types and the custom handler guidance.
The local Antora build matched the previous 79 errors and 18 warnings by level, source path and message.

## Rebase onto the Wicket MOTD archive

The framework pin moved from `c3275c156c1` to `0cf5fe8eaa6` after the rebase onto `40a00521ec4`.
Only OpenSpec files differ between those framework revisions.
Viewer `e80cc39` selects that revision for both standalone CI and the migration guide link.
The first run stopped when the sandbox blocked embedded Tomcat from opening a port.
With local socket access, `MAVEN_ARGS=-o bash .github/verify.sh "$CAUSEWAY" "$repo"` passed installation, validation and clean verification across all ten viewer projects.
