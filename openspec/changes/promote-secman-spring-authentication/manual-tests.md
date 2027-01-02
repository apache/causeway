# CAUSEWAY-4096 manual tests

Use JDK 21, Maven 3.9.13 and Node 26 from the framework root.
Select the matching viewer revision for the combined build.
For an unpublished pair, obtain both local branches before checking out the gitlink.
Use a disposable Maven repository for all steps and remove only that repository after testing.

## MT-1 Independent opt-in authentication

**Given** a core checkout without the viewer and a separate application importing the matching Causeway BOM.

**When** installing the extension and running the bridge tests, use the following commands.

```sh
repo=$(mktemp -d)
mvn -Dmaven.repo.local="$repo" -f supplemental-model/pom.xml install
mvn -Dmaven.repo.local="$repo" -DskipTests install
mvn -Dmaven.repo.local="$repo" -pl extensions/security/secman/authentication-spring test
```

Add the versionless dependency from the SecMan local Spring authentication guide to the application.
Check its dependency tree and compare Spring beans with and without the explicit module import, using the SecMan JPA and Spring encryption modules with an existing application filter chain.

**Then** the dependency resolves without Web Components and scanning alone leaves custom providers unchanged.
The explicit import supplies one named SecMan provider without adding a viewer route or filter chain.

Result:

## MT-2 Credentials and account status

**Given** the fixtures in `SecmanAuthenticationBridgeTest` from MT-1 and the host HTTP security suites.

**When** authenticating the unlocked user with matching and incorrect passwords, then testing absent, locked and passwordless accounts and simulated repository and interaction errors.

**Then** only matching unlocked credentials succeed.
The hosts expose the same invalid-credentials response for rejected accounts and no internal details on lookup failure.

Result:

## MT-3 Identity and credential lifetime

**Given** the MT-1 principal with role `petclinic-user`, tenancy `/clinic/eu`, French language, German number locale and UK time locale.

**When** the provider manager authenticates the user, inspect the converted and refined identity and round-trip the erased principal through serialization.

**Then** the effective role and all preferences survive conversion, the converter performs no additional lookup and retained credentials are empty.
Check both the serialization and configured-provider tests.

Result:

## MT-4 Existing viewer compatibility and test ownership

**Given** the updated viewer pin, a machine permitted to bind loopback ports and a Playwright-compatible Chromium installation.

**When** running the following commands with the repository from MT-1, use a separate viewer clone outside the framework for the standalone check.

```sh
viewer=$(mktemp -d)
git clone --local viewers/webcomponents "$viewer"
git -C "$viewer" checkout "$(git rev-parse HEAD:viewers/webcomponents)"
mvn -Dmaven.repo.local="$repo" -f "$viewer/pom.xml" clean verify
mvn -Dmaven.repo.local="$repo" -Pviewer-webcomponents -pl extensions/security/secman/authentication-spring,viewers/webcomponents/sample-html,viewers/webcomponents/sample-htmx-petclinic,viewers/webcomponents/sample-vue-petclinic -am verify
cd "$viewer"
mvn -Dmaven.repo.local="$repo" -Pplaywright -pl sample-htmx-petclinic -am -Dtest=PetClinicHtmxSecuredApplication_IntegTest,PetClinicHtmxSecuredPlaywrightTest -Dsurefire.failIfNoSpecifiedTests=false test
mvn -Dmaven.repo.local="$repo" -Prun-sample-vue-petclinic-secured -pl sample-vue-petclinic -am -Dtest=PetClinicVueSecuredApplication_IntegTest,PetClinicVueSecuredPlaywrightAcceptance -Dsurefire.failIfNoSpecifiedTests=false test
```

**Then** confirm the framework bridge suite and every named viewer suite ran without skips.
Check that the five viewer libraries exclude the old bridge and both hosts use the framework extension.
The secured integration and Playwright suites passed on both hosts after loopback access was enabled.

Result:

## MT-5 Secured Petclinic browser journeys

**Given** the viewer clone from MT-4 with its embedded sample database, launch `./sample-htmx-petclinic/run-secured.sh` and `./sample-vue-petclinic/run-secured.sh` separately with the same Maven repository argument.

**When** visiting `http://localhost:8080/htmx/object/petclinic.PetOwner/s_owner-mary` or the equivalent `/vue/object/petclinic.PetOwner/s_owner-mary`, try an incorrect password and then the sample-only credentials `sven` and `pass`.
Open a pet, inspect authenticated GraphQL requests and sign out from the menu.

**Then** login restores the protected route with a new session identifier, the user menu reflects the authenticated identity and GraphQL requests carry CSRF tokens.
Logout invalidates the session and the protected page requires login again.
Stop each server and remove the disposable clone after testing.
The automated browser journeys cover these outcomes on both hosts.

Result:

## MT-6 Guide navigation

**Given** the integrated Antora site built from the pinned pair.

**When** following Local Spring authentication from the SecMan setup guide, then following each host security link and returning to the framework guide.

**Then** all links resolve and the guide lists the replacement coordinate, module, provider qualifier and serialized session migration.

Result:

## MT-7 Classpath-only Spring Boot regression

**Given** the Boot servlet consumer in regressiontests/bootstrapping with the extension on its test classpath and no import or pre-existing chain.

**When** running the following from the root.

```sh
mvn -Dmodule-all -pl regressiontests/bootstrapping -am -Dtest=SecmanAuthenticationOptInTest -Dsurefire.failIfNoSpecifiedTests=false test
```

**Then** the test report records a successful mock web context without a default filter chain or SecMan provider.
For an additional consumer check, add only the extension dependency to a disposable ordinary Vue Petclinic checkout and check that the existing bypass setup remains active.

Result:
