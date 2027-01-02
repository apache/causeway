# Independent review of promote-secman-spring-authentication

I compared framework baseline `7c00703db33` through `2177cb3941f`, including proposal `1067e3d3dcf`, extension `e236a94e75f`, pin `1523930a399` and the task and manual test updates in tree4.
I compared viewer baseline `c081e904` with `3bee21c`.
The deferred M3 plan is outside this review.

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

At `1523930a399` the extension brought in Boot servlet security directly and through `security/spring/pom.xml:59`.
The mock Vue Petclinic bypass smoke test detected an unwanted `springSecurityFilterChain` before the fix.
Commit `2177cb3941f` excludes the transitive starter and marks the direct one optional in `extensions/security/secman/authentication-spring/pom.xml:39-62`.
The prerequisite is documented in `extensions/security/secman/adoc/modules/secman/pages/authentication-spring.adoc:12-14`.
The updated external consumer classpath contains the extension and excludes both the Boot security starter and Boot security auto-configuration artifact.
The bypass smoke test passed after the change.
The new Boot servlet context regression test at `regressiontests/bootstrapping/src/test/java/org/apache/causeway/testdomain/bootstrapping/SecmanAuthenticationOptInTest.java:33-41` passed with the extension on its test classpath.
It checks for both an unwanted filter chain and an unwanted provider.
Both hosts declare their own starter and the repeated host security and secured mock credential tests passed.
No further action is needed on this finding.

### Checks and remaining evidence

I ran strict change validation and whitespace checks for both revision ranges and inspected the build logs.
The framework build, old viewer compilation, external BOM consumer, nine bridge tests, both host security suites and two mock Petclinic credential checks passed.
These cover credential checks, principal conversion, erasure, serialization and host HTTP policies.
The full standalone and combined runs failed in the sample applications with socket permission errors.
The secured integration and Chromium suites could not establish live browser or GraphQL behaviour.
Rerun tasks 2.4, 3.4 and 3.5 in an environment with loopback access.
The framework pin in `viewers/webcomponents/.github/framework-revision:1` and viewer gitlink are local.
The viewer still selects the initial extension revision `e236a94e75f` for standalone CI.
Both secured hosts already declare the starter and the default Vue application omits the extension, so the standalone selection does not alter those existing consumers.
Verify remote reachability in framework-extension, viewer, framework-gitlink order before publication.
