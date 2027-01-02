# Independent review of promote-secman-spring-authentication

I reviewed the framework from `a4dea92d584` through `bed085bd9aa`, including the pending verification notes in tree4.
The implementation comprises proposal `810062ae409`, extension `a9f6ab7b411`, Boot opt-in correction `c3275c156c1` and viewer selection `4b3eafe74f6`.
I excluded the unrelated CAUSEWAY-4056 planning commit `cb3dcaca84d`.
I compared viewer baseline `de47a3d` with `f08a0c1` and verified that its standalone CI selects the corrected framework revision.

## Regressions introduced by this change

No regression found for either existing host.
The initial standalone dependency opt-in issue is resolved.

## Pre-existing defects

### P3 Preserve a single occurrence of each effective role

The original viewer converter at `viewers/webcomponents/security-secman/src/main/java/org/apache/causeway/viewer/webcomponents/security/secman/AuthenticationConverterOfSecmanUserDetails.java:39-41` and its replacement both copy the principal's roles.
The unchanged `extensions/security/secman/integration/src/main/java/org/apache/causeway/extensions/secman/integration/usermementorefiner/UserMementoRefinerFromApplicationUser.java:53-55` then appends the same assignments.
Consumers enumerating refined roles can see duplicates even though effective membership is unchanged.
Consider a separate idempotence test and append only missing role names.

## Verification and open questions

### Resolved P1 Prevent implicit Spring Boot authentication on the new dependency path

At `a9f6ab7b411` the extension brought in Boot servlet security directly and through `security/spring/pom.xml:59`.
The mock Vue Petclinic bypass smoke test detected an unwanted `springSecurityFilterChain` before the fix.
Commit `c3275c156c1` excludes the transitive starter and marks the direct one optional in `extensions/security/secman/authentication-spring/pom.xml:39-62`.
The prerequisite is documented in `extensions/security/secman/adoc/modules/secman/pages/authentication-spring.adoc:12-14`.
The updated external consumer classpath contains the extension and excludes both the Boot security starter and Boot security auto-configuration artifact.
The bypass smoke test passed after the change.
The new Boot servlet context regression test at `regressiontests/bootstrapping/src/test/java/org/apache/causeway/testdomain/bootstrapping/SecmanAuthenticationOptInTest.java:33-41` passed with the extension on its test classpath.
It checks for both an unwanted filter chain and an unwanted provider.
Both hosts declare their own starter and the repeated host security and secured mock credential tests passed.
No further action is needed on this finding.

### Checks and remaining evidence

I ran strict validation of the active change and whitespace checks for both revision ranges and the framework working tree and index.
I inspected the build logs and the before-and-after Boot regression evidence.
The full-access runs supersede the initial sandbox socket failures.

The standalone verification script used viewer `f08a0c1` against its recorded framework revision `c3275c156c1` and passed all ten viewer projects.
The external BOM consumer, 70-project test compilation and bootstrapping verification passed.
The bootstrapping run included the new opt-in test and one existing skip in `SpringServiceProvisioningTest`.
The duplicate `wicket-tester` warning was already present in the upstream baseline at `bom/pom.xml:1501,1549` and is unrelated to this migration.

The latest combined verification passed all 70 projects, including nine bridge tests, 24 host security tests and 413 Node tests.
Maven emitted an activation warning for `viewer-webcomponents`, but the reactor summary confirms that all ten viewer projects ran successfully.
The dedicated secured suites passed all six integration tests and both Chromium journeys without skips.
The ordinary browser runs also passed all 11 HTMX and nine Vue tests.

I checked both directions of the rendered SecMan and viewer guide links.
The Antora build from a regular clone produced the same 79 errors and 18 warnings as the rebased documentation baseline.

The first full-access run reported two HTTP 404 responses for the disposable owner's grid and agreement during deletion in the ordinary HTMX test at `viewers/webcomponents/sample-htmx-petclinic/src/playwright/java/org/apache/causeway/viewer/webcomponents/sample/htmx/petclinic/PetClinicHtmxPlaywrightTest.java:857,1097-1098`.
All 11 ordinary HTMX browser tests passed on the immediate rerun without source changes.
The sample and its test are unchanged from the viewer baseline and there is insufficient evidence to attribute the intermittent response to the migration.

The pins remain local.
Before publishing the parent gitlink, confirm that the framework commit from `viewers/webcomponents/.github/framework-revision:1` and then the selected viewer commit are remotely retrievable.
