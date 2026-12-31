# Core launcher retirement checks

Use Git, Bash, Python 3, JDK 21, Maven 3.9.13 and network access for public dependencies.
Start each scenario in a disposable clone of this change.
Keep logs outside the checkout and discard the clone and temporary repository after inspection.

## MT-1 [Native development](specs/local-development-builds/spec.md)

**Given** a standalone clone without submodules, set JAVA_HOME to JDK 21 and use a fresh local Maven repository.

**When** following the README bootstrap and running `mvn -pl commons -am clean install`.

**Then** the reactor builds the parent and Commons without Docker or the workspace.
Resolve the installed JAR from another directory with `mvn -o org.apache.maven.plugins:maven-dependency-plugin:3.11.0:copy -Dartifact=org.apache.causeway.commons:causeway-commons:4.0.0-SNAPSHOT -DoutputDirectory=.` using the same repository.
Compare the downloaded JAR with the Commons target artifact.

Result:

## MT-2 [Image inputs and optional viewer](specs/image-build-commands/spec.md)

**Given** core at this revision and the pinned viewer initialised with `git submodule update --init -- viewers/webcomponents`.

**When** running `python3 scripts/ci/check-optional-modules.py`, `bash scripts/ci/check-viewer-docs.sh` and `mvn -Pviewer-webcomponents -pl .,viewers/webcomponents validate` after bootstrap.

**Then** the optional module tests cover marker, profile and missing checkout cases.
Both real aggregators validate and `git diff 56070e871c8 HEAD -- viewers/webcomponents scripts/ci/viewer-tests.list pom.xml` is empty.

Result:

## MT-3 [Committed verification](specs/containerised-build-verification/spec.md)

**Given** the contributor guide and the build-image README at e844ff9.

**When** inspecting the examples and running `./build.sh --help` in a release workspace clone.

**Then** core has no root build.sh, image lock or private launcher tests.
The instructions select the workspace for verification and use the image repository's own smoke script for an unpublished image.
To replay a public commit with Docker, follow the guide with CORE_SHA set to 56070e871c86a2330a690f81fd614508b675962b.

Result:

## MT-4 [Hosted comparisons](specs/parallel-container-ci/spec.md)

**Given** the [successful workspace run](https://github.com/apache/causeway-workspace/actions/runs/53005841943).

**When** inspecting its four verification outcomes and `git diff --name-status 56070e871c8 HEAD -- .github/workflows scripts/ci`.

**Then** each scope passed for pinned inputs and main.
Only the experimental workflow and image lock disappear in these directories.
The primary core workflow and its scripts remain unchanged.

Result:

## Evidence

The standalone bootstrap and scoped install passed with JDK 21.0.10 and Maven 3.9.13 using a temporary repository.
Commons reported 352 tests, 12 skipped, no failures or errors.
The offline copy initially requested an uncached default plugin and passed with the bootstrapped version 3.11.0, yielding an identical JAR.
Module selection, viewer playbook checks and actual viewer profile validation passed.
Hosted run 53005841943 passed on workspace revision 034aa9d3bde2b630ace25fc4f6a28221066c6cbc before retirement.
IntelliJ import, a full native reactor build and hosted execution against this unpublished revision remain *unverified*.
