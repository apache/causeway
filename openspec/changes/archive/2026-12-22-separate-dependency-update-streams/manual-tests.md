# Causeway update checks

Use Git, GitHub CLI with read access and disposable checkouts with JDK 21, Maven 3.9.13 and Node 26.
Discard test checkouts and caches afterwards.

## MT-1 — Separate queues

[Independent update queues](specs/dependency-update-ownership/spec.md#requirement-independent-update-queues)

**Given** Causeway main without submodules and a viewer-only dependency such as the PDF.js npm package.

**When** comparing `git ls-files '*pom.xml'`, .github/dependabot.yml, both repositories' Dependabot job logs and actual bot PRs after rollout.

**Then** core Maven and Actions jobs still discover the root build and workflows, while the viewer PR edits its own manifest and lockfile.
A version inherited from the Causeway BOM remains in core.
Distinguish retries of legacy updates from new discoveries.
Post-extraction core discovery remains *unverified*.

Result:

## MT-2 — Pin control

[Deliberate integration](specs/dependency-update-ownership/spec.md#requirement-deliberate-integration)

**Given** a fresh Causeway clone and the selected viewer SHA available in a separate checkout.

**When** recording `git rev-parse HEAD:viewers/webcomponents` before and after a viewer dependency or baseline merge, then staging the reviewed candidate in a disposable clone following the contributor guide.

**Then** a child merge leaves the recorded pin unchanged.
In a fresh checkout, the guide must initialise the viewer and confirm the exact reviewed SHA before Maven runs.
Repeat with an invalid SHA and confirm the command stops before Maven.
Only the deliberate update appears in `git diff --cached --submodule=log`.
Install supplemental-model and run `mvn -Pviewer-webcomponents clean verify` with the same Maven cache.
Confirm the combined build and record both SHAs.
Repeat with the original pin for rollback.
Hosted child merges and rollback remain *unverified*.

Result:

## MT-3 — Onboarding

[Repository onboarding and controls](specs/dependency-update-ownership/spec.md#requirement-repository-onboarding-and-controls)

**Given** the [contributor guide](../../../../antora/components/conguide/modules/ROOT/pages/building-apache-causeway.adoc) and a candidate app such as HelloWorld.

**When** following the checklist and comparing repository settings with .asf.yaml and the default branch.

**Then** the checklist covers standalone verification, version targets, alert status and automated security PRs independently.
Record inaccessible settings as unknown with a request for ASF confirmation.
Actual app onboarding remains *unverified* until the relevant roadmap step.

Result:
