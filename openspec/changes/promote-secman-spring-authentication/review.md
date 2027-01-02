# Independent review of promote-secman-spring-authentication

I compared framework baseline `7c00703db33` with `1523930a399`, including proposal `1067e3d3dcf`, implementation `e236a94e75f` and the local task and manual test updates in tree4.
I compared viewer baseline `c081e904` with `3bee21c`.
The deferred M3 plan is outside this review.

## Regressions introduced by this change

No regression found for either existing host.
The new standalone dependency has an opt-in requirement gap described below.

## Pre-existing defects

### P3 Preserve a single occurrence of each effective role

The original viewer converter at `viewers/webcomponents/security-secman/src/main/java/org/apache/causeway/viewer/webcomponents/security/secman/AuthenticationConverterOfSecmanUserDetails.java:39-41` and its replacement both copy the principal's roles.
The unchanged `extensions/security/secman/integration/src/main/java/org/apache/causeway/extensions/secman/integration/usermementorefiner/UserMementoRefinerFromApplicationUser.java:53-55` then appends the same assignments.
Consumers enumerating refined roles can see duplicates even though effective membership is unchanged.
Consider a separate idempotence test and append only missing role names.

## Verification and open questions

### P1 Prevent implicit Spring Boot authentication on the new dependency path

The extension in `extensions/security/secman/authentication-spring/pom.xml:39-54` brings in `spring-boot-starter-security` directly and through `security/spring/pom.xml:59`.
A Boot servlet application using Causeway bypass without its own security chain, such as the default application in `viewers/webcomponents/sample-vue-petclinic/src/main/java/org/apache/causeway/viewer/webcomponents/sample/vue/petclinic/PetClinicVueApplication.java:34-41`, can acquire a default login challenge merely by adding the extension dependency.
This contradicts the classpath-only guarantee in `extensions/security/secman/adoc/modules/secman/pages/authentication-spring.adoc:44`.
The scan test in `extensions/security/secman/authentication-spring/src/test/java/org/apache/causeway/extensions/secman/authentication/spring/SecmanAuthenticationBridgeTest.java:126` uses a plain Spring context that never exercises Boot auto-configuration.
I traced the external BOM consumer's compile classpath and inspected Boot 4.2.1's conditional default servlet chain with javap, which requires authentication for every request.
Make Boot security an explicit application prerequisite on both dependency paths and test a mock servlet Boot consumer without an extension import or a pre-existing chain.
Both host modules already declare the starter.

### Checks and remaining evidence

I ran strict change validation and whitespace checks for both revision ranges and inspected the build logs.
The framework build, old viewer compilation, external BOM consumer, nine bridge tests, both host security suites and two mock Petclinic credential checks passed.
These cover credential checks, principal conversion, erasure, serialization and host HTTP policies.
The full standalone and combined runs failed in the sample applications with socket permission errors.
The secured integration and Chromium suites could not establish live browser or GraphQL behaviour.
Rerun tasks 2.4, 3.4 and 3.5 in an environment with loopback access.
The framework pin in `viewers/webcomponents/.github/framework-revision:1` and viewer gitlink are local.
Verify remote reachability in framework-extension, viewer, framework-gitlink order before publication.
