# Independent repositories and coordinated releases

[CAUSEWAY-4087](https://issues.apache.org/jira/browse/CAUSEWAY-4087) tracks this roadmap and its sixteen changes.

Causeway will coordinate one version, one signed source distribution and one ASF release vote across six Apache repositories.
Core committers can merge changes while viewer-webcomponents is temporarily incompatible.
The complete release must work together.

## Planned changes

These are proposal drafts in suggested order.
When promoting a draft, check current evidence, identify the owning repositories and prepare design, capability deltas and tasks in each affected worktree.
Keep one active change per worktree and link related changes across repositories.
Update this index as work progresses.

| Step | Proposal | Owners | Status |
|---|---|---|---|
| 1 | [Establish optional submodule builds](../../changes/archive/2026-12-21-establish-optional-submodule-builds/proposal.md) | Causeway | Archived |
| 2a | [Restore viewer build health](../../changes/archive/2026-12-21-restore-webcomponents-build-health/proposal.md) | Causeway | Archived |
| 2b | [Extract viewer-webcomponents with history](../../changes/archive/2026-12-21-extract-webcomponents-viewer/proposal.md) | Causeway and viewer-webcomponents | Archived |
| 3 | [Separate dependency updates and CI](../../changes/archive/2026-12-22-separate-dependency-update-streams/proposal.md) | All six repositories | Archived |
| 3b | [Migrate viewer OpenSpec history](../../changes/archive/2026-12-30-migrate-viewer-openspec-history/proposal.md) | Causeway and viewer-webcomponents | Archived |
| 3c | [Establish a containerised build environment](../../changes/archive/2026-12-30-establish-containerised-build-environment/proposal.md) | Causeway and causeway-build-image | Archived |
| 3d | [Consolidate local build procedures and documentation](../../changes/archive/2026-12-30-consolidate-local-builds/proposal.md) | Causeway | Archived |
| 3e | [Introduce parallel containerised CI](../../changes/archive/2026-12-31-add-parallel-container-ci/proposal.md) | Causeway | Archived |
| 4 | [Integrate HelloWorld and SimpleApp](integrate-standalone-starter-apps/proposal.md) | Causeway, HelloWorld and SimpleApp | Planned |
| 5 | [Modernise Petclinic v4 and move viewer samples](modernise-petclinic-v4/proposal.md) | Petclinic, viewer-webcomponents and Causeway | Planned |
| 6 | [Integrate ReferenceApp](integrate-referenceapp/proposal.md) | ReferenceApp and Causeway | Planned |
| 7 | [Extend SimpleApp and retire sample-html](extend-simpleapp-viewers/proposal.md) | SimpleApp, viewer-webcomponents and Causeway | Planned |
| 8 | [Automate two-stage builds and integration CI](orchestrate-two-stage-verification/proposal.md) | Causeway | Planned |
| 8b | [Prepare releases in the build container](prepare-containerised-releases/proposal.md) | Causeway and causeway-build-image | Planned |
| 9 | [Coordinate releases and verify the source distribution](coordinate-framework-and-app-releases/proposal.md) | All six repositories | Planned |
| 10 | [Evaluate GraphQL consumer contract testing](evaluate-graphql-consumer-contracts/proposal.md) | Causeway and viewer-webcomponents | Future investigation |

Step 2a merged independently in [PR #3991](https://github.com/apache/causeway/pull/3991).
Step 2b reproduced the baseline in the standalone viewer and with the pinned submodule.
Step 3c proves clean core and combined viewer builds.
Step 3d documents and consolidates local builds, then step 3e exercises the same commands in a separate, non-blocking workflow.
Both steps leave existing CI and its supporting scripts unchanged.
Consult the committer responsible for CI before considering any migration.
Step 4 adds independent starter builds.
Step 8 extends the same entry point to the four apps and step 8b adds credential handling before the step 9 rehearsal.
Extend the independent viewer CI as apps join.
App migrations can proceed in parallel once their framework dependencies are available.
Keep existing release procedures usable during migration and rehearse step 9 before the first combined release.
Step 10 is optional.

## Repository boundaries

The `apache/causeway-build-image` repository supplies independently versioned tooling with its own CI and dependency updates.
Core pins the image and owns build and release orchestration.
The image stays outside the six source trees and requires no additional submodule.
Native Maven builds remain supported.

The Causeway repository records five direct Git submodule pins.
Each child owns its development history, CI, dependency updates, specifications and application or viewer behaviour.
Core retains shared framework contracts including the GraphQL API and cross-repository release requirements.
The [framework plans](../web-component-viewer/) identify the viewer-owned drafts and the shared integration work.
Use the [archive transfer procedure](../../archive-transfer.md) to preserve evidence and cross-references for changes spanning repositories.

| Path in apache/causeway | Apache repository | Responsibility |
|---|---|---|
| `viewers/webcomponents` | `causeway-viewer-webcomponents` | Foundation, HTMX, Vue and security integrations |
| `apps/helloworld` | `causeway-app-helloworld` | Minimal Wicket-only starter |
| `apps/simpleapp` | `causeway-app-simpleapp` | Wicket by default, HTMX and Vue selectable |
| `apps/petclinic` | `causeway-app-petclinic` | Shared business domain with side-by-side Wicket, HTMX and Vue |
| `apps/referenceapp` | `causeway-app-referenceapp` | Side-by-side viewer demonstrations and feature comparison |

Each app owns its viewer integrations, fixtures and end-to-end examples.
Keep viewer libraries buildable without any app checkout.
Use JPA for v4 applications, with `v4` tracking the latest approved release and `v4-SNAPSHOT` tracking development.
Preserve v2 and v3 access.
Petclinic tutorial tag retirement is independent of this roadmap.

## Build and release contract

1. A plain clone builds core with the existing Maven command.
   A local ignored marker or explicit Maven profile opts into the viewer independently of whether its sources are present.
   CI and releases select inputs explicitly.
2. Install the framework, including the viewer for full builds, into a local Maven repository.
   Build the selected applications separately against those artifacts.
   Keep application POMs independent of the workspace layout and use explicit versions throughout.
3. Automate both stages with one entry point and a fresh shared Maven repository for release verification.
   Test pinned revisions for reproducibility and latest development revisions for compatibility drift.
   Do not advance pins automatically when a child Dependabot PR merges.
4. Include all six source trees in the release archive.
   Verify the extracted archive without Git, sibling repositories or preinstalled Causeway artifacts.
   Publish the framework and viewer to Maven Central.
   The working assumption is source-only distribution for the four apps.
5. Use the same app commits for release verification and public starter clones.
   Verify HelloWorld and SimpleApp using documented commands outside the workspace with no staging settings or frontend prerequisites for Wicket.

## Starting points

- [Root reactor and source assembly](../../../pom.xml)
- [Dependency update configuration](../../../.github/dependabot.yml)
- [Release guide](../../../antora/components/comguide/modules/ROOT/pages/cutting-a-release.adoc)
- [Release verification script](../../../scripts/verify-causeway-release.sh)
