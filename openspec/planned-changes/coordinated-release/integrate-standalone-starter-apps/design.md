## Context

[Optional builds](../../../specs/optional-submodule-builds/spec.md) exclude applications from the reactor.
[Step 3](../../../changes/archive/2026-12-22-separate-dependency-update-streams/design.md) assigns each repository its own verification and update queue.
The viewer is already pinned, while the guide and one [viewer contract](../../../specs/webcomponents-repository-integration/spec.md) describe all applications as future work.

## Goals / Non-Goals

Let release maintainers reproduce both development starters and let new developers use a stable standalone clone.
Keep the viewer optional, the app markers reserved and the default framework build unchanged.
Leave Petclinic, ReferenceApp, extra SimpleApp viewers, source distribution assembly and a common automation entry point to later steps.

## Decisions

### Select exact revisions

Keep the public default on a usable release while the apps prepare v4 and v4-SNAPSHOT.
Record the source and replacement refs alongside the verified framework SHA.
Select reviewed, publicly retrievable v4-SNAPSHOT commits for development pins.
In `apache/causeway-workspace`, register `repos/causeway-app-helloworld` and `repos/causeway-app-simpleapp` with https://github.com/apache/causeway-app-helloworld.git and https://github.com/apache/causeway-app-simpleapp.git respectively.
Use ordinary mode 160000 entries so a checkout reproduces the tested pair even when upstream branches move.
Each path can be initialised independently without fetching the viewer or the other starter.
The viewer remains a nested submodule of `repos/causeway`.
Neither starter is a submodule of core.

### Build in two stages

In an isolated Maven repository install supplemental-model and then the framework from the recorded source revision using JDK 21.
Core alone suffices for these Wicket checks.
Build each app separately with Maven clean install using the same repository and its own root POM.
Confirm the effective framework parent and BOM come from that installation and repeat from a separate app clone.
Do not add app modules to the root POM or require a filesystem path to core.

Test public defaults and the candidate stable v4 clones outside the workspace with a different empty cache for each.
Use only the published README commands, ordinary repository settings and no Node toolchain.
Start one application at a time on port 8080, exercise its documented Wicket login and stop it before the next run.
Record the branch, commit, Java and Maven versions, commands and outcomes.

### Keep release verification usable

Audit scripts/verify-causeway-release.sh and the release guide for assumptions about JPA branch and archive names.
Preserve access to existing release candidates and historical refs.
Keep staged artifact selection in explicit verification settings and exercise the current candidate flow before retiring any legacy lookup.

## Risks / Trade-offs

A stale local Maven cache can conceal an unpublished parent or a broken child reference.
Use clean caches and record the effective models.
If a starter fails, keep its previous public default and withhold its pin.
Revert an integrated pin independently without rewriting app history.
