# Manual tests for optional submodule builds

Use a clean worktree with JDK 21, Maven 3.9 and Python 3.
Run from the Causeway root and use a fresh worktree for marker tests so no existing marker is lost.
MT-1 through MT-3 cover the viewer profile and ignore-rule change.

## MT-1 — Independent checkout and build selection

**Given** a checkout without a viewer marker.
**When** running `python3 scripts/ci/check-optional-modules.py` and then `mvn validate`.
**Then** all 12 isolated checks pass, including absent sources, populated app paths, app markers and skip.essential.
The real default build contains no webcomponents projects and matches the previous 165-project reactor at this revision.

Result:

## MT-2 — Explicit or persistent viewer selection

**Given** the tracked viewer sources with no local marker.
**When** running the following commands in order.

```bash
mvn -Pviewer-webcomponents -pl .,viewers/webcomponents validate
mkdir -p .build
touch .build/viewer-webcomponents
git check-ignore .build/viewer-webcomponents
mvn -pl .,viewers/webcomponents validate
mvn -Pviewer-webcomponents -Dmodule-all -pl .,viewers/webcomponents,antora,regressiontests validate
rm .build/viewer-webcomponents
mvn validate
```

**Then** the first two selections each contain the root and viewer aggregators once.
Git ignores the marker.
The combined selection adds Antora and regression tests once each.
The final build excludes the viewer.

Result:

## MT-3 — Missing selected viewer

**Given** the temporary layouts created by the selection check.
**When** running `python3 scripts/ci/check-optional-modules.py`.
**Then** both missing-viewer cases report success because Maven fails with the viewer path for each activation method.
The real viewer checkout remains untouched.

Result:

## MT-4 — Contributor checkout guidance

**Given** the contributor build guide and a clean parent checkout.
**When** checking the five planned paths and following the selective initialisation and branch instructions after migration.
**Then** the selected child starts at the recorded SHA, other children stay untouched and the proposed pin points to a published child commit.
Actual submodule operations are *unverified* until migration.

Result:

## Separate compatibility checks

The root-only `mvn -N verify` passed.
An unrestricted `mvn -Pviewer-webcomponents validate` failed resolving the shared Petclinic domain JAR in the Vue sample before packaging.
Use the aggregator checks above for selection.
A JDK 21 `test-compile` run selecting the root, viewer aggregator and all ten viewer children with `-am -fae` passed 70 of 71 projects.
The HTMX sample's PetClinicHtmxApplication_IntegTest imports com.fasterxml.jackson.databind at lines 29–30, which was absent from the test classpath.
Recheck both issues during viewer migration.
