# Local development checks

Use disposable clones, a regular user, Git, Bash, Python 3 and a local Linux Docker engine with public dependency access.
Keep the log paths printed by the launcher until inspection.
Use JDK 21 and Maven 3.9.13 for native checks.
Discard trial clones and their caches afterwards.

## MT-1 — Edit and install core

[Working tree](specs/local-development-builds/spec.md#requirement-install-a-selected-working-tree) · [Artifacts](specs/local-development-builds/spec.md#requirement-reusable-development-artifacts)

**Given** a fresh core clone without submodules.

**When** running the following from its root.

```bash
echo '<!-- step3d-local -->' >> commons/src/main/resources/org/apache/causeway/commons/io/prettyprint.xslt
./build.sh install
repo="$PWD/.build/maven-repository"
jar="$repo/org/apache/causeway/commons/causeway-commons/4.0.0-SNAPSHOT/causeway-commons-4.0.0-SNAPSHOT.jar"
unzip -p "$jar" org/apache/causeway/commons/io/prettyprint.xslt | grep step3d-local
git status --short
```

**Then** the core build succeeds, the resource contains the edit and only that edit is visible in Git.
Check the log for the cache location, image, bootstrap and selected reactor.

Result:

## MT-2 — Reuse and viewer selection

[Working tree](specs/local-development-builds/spec.md#requirement-install-a-selected-working-tree) · [Artifacts](specs/local-development-builds/spec.md#requirement-reusable-development-artifacts)

**Given** the first installation and a separate Maven consumer depending on `org.apache.causeway.commons:causeway-commons:4.0.0-SNAPSHOT`.
Import `org.apache.causeway:causeway-bom:4.0.0-SNAPSHOT` in dependency management with type `pom` and scope `import`.
Use a class calling `org.apache.causeway.commons.internal.base._Strings.isNullOrEmpty("example")`.
Record the inode and change time of a downloaded plugin such as `maven-install-plugin-3.1.4.jar`.

**When** compiling offline and installing an edited viewer.

```bash
mvn -o -Dmaven.repo.local="$repo" -Dmaven.compiler.release=21 -f ../consumer/pom.xml org.apache.maven.plugins:maven-compiler-plugin:3.16.0:compile
git submodule update --init -- viewers/webcomponents
git -C viewers/webcomponents switch -c trial
git -C viewers/webcomponents commit --allow-empty -m 'Trial viewer branch'
touch .build/viewer-webcomponents
resource=htmx/src/main/resources/local-trial.txt
mkdir -p "viewers/webcomponents/$(dirname "$resource")"
echo viewer-trial > "viewers/webcomponents/$resource"
git -C viewers/webcomponents add "$resource"
echo viewer-actual > "viewers/webcomponents/$resource"
./build.sh install --viewer
unzip -p "$(find "$repo" -name 'causeway-viewer-webcomponents-htmx-4.0.0-SNAPSHOT.jar' | head -1)" local-trial.txt
```

**Then** the consumer compiles, the viewer revision matches the trial branch and the HTMX JAR contains `viewer-actual`.
The downloaded plugin is unchanged.
Check that the logs identify the installation and current viewer SHA.

Result:

## MT-3 — Clean inputs and recovery

[Artifacts](specs/local-development-builds/spec.md#requirement-reusable-development-artifacts) · [Guidance](specs/local-development-builds/spec.md#requirement-local-build-guidance)

**Given** another disposable checkout with its viewer at the committed pin.

**When** placing invalid XML in both working-tree root POMs, creating the marker and putting a corrupt Commons snapshot under `.build/maven-repository`, run `./build.sh verify` and `./build.sh verify --viewer`.
Run `python3 scripts/ci/test-container-build.py` in the original clean checkout.

**Then** both scopes verify the committed inputs with separate fresh Maven repositories.
The core run excludes the viewer and the combined run checks viewer test outcomes.
Offline tests check the absence of a cache mount, errors, symlinks, missing inputs and viewer selection.

Result:

## MT-4 — Native and IDE setup

[Guidance](specs/local-development-builds/spec.md#requirement-local-build-guidance)

**Given** a checkout without local edits, follow the README link to the contributor guide.

**When** bootstrapping native Maven with the documented JDK, run `mvn -pl commons -am verify` and `python3 scripts/ci/check-optional-modules.py`.
Initialise the viewer, create the marker and run `mvn -pl .,viewers/webcomponents validate`.
Open the root POM in IntelliJ and reload with and without viewer selection.

**Then** native verification and profile checks succeed without Docker.
The IDE module list follows Maven selection.

Result:

## Verification record — 2026-12-30

Docker trials used Linux ARM64, pinned image 1.1.0 and the launcher at `6feada310da`.
The launcher, runner and staging helper are byte-identical to implementation commit `4432ccae00a`, which also includes the offline tests.
All nine offline launcher tests passed.

- MT-1 passed with 165 modules and the edited XSLT in the installed JAR.
  An invalid supplemental POM in another clone failed during bootstrap with a retained log.
  Moving the cache aside preserved the marker.
- MT-2 passed with 176 modules and the working-tree resource in the HTMX JAR from a separate local viewer branch.
  The cached plugin inode and change time matched across installations.
  An offline consumer initially lacked transitive versions selected without dependency management.
  Importing the installed BOM aligned the dependencies and the offline compiler produced `Consumer.class`.
- MT-3 passed with 165 and 176 modules using the pinned viewer `c081e904a4f` for the latter.
  Both ignored deliberately invalid local POMs, the corrupt cached snapshot and the native marker.
  The combined run confirmed both Node suites and all eight Java test modules.
- MT-4 passed for native JDK 21.0.10, Maven 3.9.13, clean bootstrap, Commons verification, all twelve selection checks and marker-based validation of the real root and viewer aggregators.
  IntelliJ GUI import and native AMD64 execution remain *unverified*.
