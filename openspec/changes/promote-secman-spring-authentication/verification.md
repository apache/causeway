# Verification for CAUSEWAY-4096

The local integration uses framework revision `30b6ebed614164f16c6ecbca245a54011f6c947d`, viewer `4e1ea52cdecfd1ea2b98efd3d9c3fd778edb4c3d` and parent pin `5de32eaae86`.
The two pins remain local.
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

At `30b6ebed614` the framework excludes the transitive Spring Boot security starter and makes its own starter dependency optional.
Existing HTMX and Vue hosts supply the starter explicitly.
The rebased viewer CI pin includes the corrected dependency graph.

A temporary ordinary Vue Petclinic mock servlet test with only the extra extension dependency reproduced the unintended filter chain before the fix and passed afterwards.
The permanent `SecmanAuthenticationOptInTest` passed in regressiontests/bootstrapping.
The external BOM consumer compiled again without spring-boot-starter-security.
All nine bridge tests, 24 host security tests and both secured application mock servlet checks passed with the corrected dependency graph.
The final scoped verify passed the bridge and bootstrapping suites with one existing skip in SpringServiceProvisioningTest.

## Verification after rebase

The framework baseline is `62fe460da91` and the viewer baseline is `de47a3d`.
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
