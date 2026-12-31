# Independent repositories and coordinated releases

[CAUSEWAY-4087](https://issues.apache.org/jira/browse/CAUSEWAY-4087) tracks this roadmap.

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
| 3f | [Move build logic into the image](../../changes/archive/2026-12-31-move-build-logic-into-image/proposal.md) | causeway-build-image and Causeway | Archived |
| 3g | [Establish the release workspace](establish-release-workspace/proposal.md) | causeway-workspace | Archived |
| 3h | [Move container verification to the workspace and retire the core launcher](../../changes/archive/2026-12-31-retire-core-build-launcher/proposal.md) | Causeway, workspace and build image | Archived |
| 3i-a | [Track the full release checklist and candidate history](track-release-progress/proposal.md) | Workspace and Committers’ Guide | Planned |
| 3i-b | [Run release checks and track evidence and approvals](execute-release-checks/proposal.md) | Workspace and build image | Planned |
| 3j | [Assist release managers with a local skill](assist-release-managers/proposal.md) | Workspace | Planned |
| 4 | [Integrate HelloWorld and SimpleApp](integrate-standalone-starter-apps/proposal.md) | Workspace, both starters and core documentation | Planned |
| 5 | [Modernise Petclinic v4 and move viewer samples](modernise-petclinic-v4/proposal.md) | Workspace, Petclinic, viewer and core | Planned |
| 6 | [Integrate ReferenceApp](integrate-referenceapp/proposal.md) | Workspace and ReferenceApp | Planned |
| Follow-up | [Standardise application branches and release names](standardise-application-branches/proposal.md) | All four application maintainers | Planned |
| Follow-up | [Rename the Antora default branch to main](rename-antora-default-branch/proposal.md) | Documentation maintainers | Planned |
| Follow-up | [Reconcile site branches with master](reconcile-site-branches/proposal.md) | Site maintainers | Planned |
| 7 | [Extend SimpleApp and retire sample-html](extend-simpleapp-viewers/proposal.md) | Workspace, SimpleApp, viewer, core and build image | Planned |
| 8 | [Automate two-stage builds and integration CI](orchestrate-two-stage-verification/proposal.md) | Workspace and build image | Planned |
| 8b | [Prepare releases in the build container](prepare-containerised-releases/proposal.md) | Workspace and build image | Planned |
| 9 | [Coordinate releases, site and source verification](coordinate-framework-and-app-releases/proposal.md) | Workspace, build image, six source repositories and site | Planned |
| 9b | [Integrate Jira and external services](integrate-release-services/proposal.md) | Workspace and build image | Planned |
| 10 | [Evaluate GraphQL consumer contract testing](evaluate-graphql-consumer-contracts/proposal.md) | Causeway and viewer-webcomponents | Future investigation |
| Parallel | [Investigate an optional sandbox for coding agents](explore-agent-sandbox/proposal.md) | Causeway and build image | Future investigation |

Step 2a merged independently in [PR #3991](https://github.com/apache/causeway/pull/3991).
Step 2b reproduced the baseline in the standalone viewer and with the pinned submodule.
Step 3c proves clean core and combined viewer builds.
Step 3d documents and consolidates local builds, then step 3e exercises the same commands in a separate, non-blocking workflow.
Both steps leave existing CI and its supporting scripts unchanged.
Consult the committer responsible for CI before considering any migration.
Step 3f moves the existing procedures into the versioned image and retains a thin core launcher.
Step 3g establishes host Git operations, an IntelliJ project and an image lock before any application pins are added.
Step 3h retired the experimental 3e workflow and core launcher after [workspace verification](https://github.com/apache/causeway-workspace/actions/runs/53005841943) passed both scopes for pinned inputs and core main.
Step 3i-a defines the complete procedure in YAML and introduces a host Python release CLI behind `./build.sh release`.
It records manual progress and candidate history in local Git commits on the workspace release branch.
The release manager pushes explicitly.
The Committers’ Guide explains the steps and remains usable during the transition.
Step 3i-b connects existing checks, tracks evidence, invalidates stale results and enforces approval and recovery rules.
Step 3j adds an optional workspace-only skill that uses the same commands and their JSON output.
Steps 4–7 migrate applications and samples while preserving independent builds.
Step 8 extends workspace CI to the standalone applications and 8b adds release credentials.
Keep current release procedures usable until step 9 has been rehearsed.
Step 9b automates selected external interactions after the manual and assisted paths are proven.
Step 10 is optional.

## Repository boundaries

Daily development uses host Git checkouts, IntelliJ and native Maven without requiring Docker or the release workspace.
The optional agent sandbox investigation can proceed in parallel with any release step.
Core owns the optional `viewers/webcomponents` gitlink and the GraphQL contract.
Each child owns its history, CI, dependency updates and specifications.
The [framework plans](../web-component-viewer/) and [archive transfer procedure](../../archive-transfer.md) cover cross-repository changes.

Release managers clone `apache/causeway-workspace` into a fresh host directory for each release.
Its main branch provides starting revisions for deliberate release assembly.
A Git tag on the workspace records the candidate's recursive gitlinks, release metadata and build image digest.
The workspace owns composition, integration CI, the authoritative release checklist and its orchestration.
`apache/causeway-build-image` owns the toolchain and versioned commands that execute individual build operations.
Updating source pins alone requires no new image.

| Host path in the release workspace | Role |
|---|---|
| `repos/causeway` | Direct submodule for core |
| `repos/causeway/viewers/webcomponents` | Nested submodule pinned only by core |
| `repos/causeway-app-helloworld` | Direct submodule for the Wicket-only starter |
| `repos/causeway-app-simpleapp` | Direct submodule for Wicket by default, HTMX and Vue selectable |
| `repos/causeway-app-petclinic` | Direct submodule for the shared domain and side-by-side viewers |
| `repos/causeway-app-referenceapp` | Direct submodule for feature comparisons across viewers |
| `repos/causeway-antora` | Direct submodule for the pinned site UI input |
| `publishing/causeway-site-staging` | Ignored ordinary clone on `asf-staging` |
| `publishing/causeway-site-production` | Ignored ordinary clone on `asf-site` |

The workspace, image, Antora UI and publishing destinations are outside the six software source trees.
Keep checkouts on the host and run builds in disposable containers.
Use `./build.sh init` for pinned inputs and both publishing clones by default.
Use `./build.sh init --no-publishing` for source-only work.
Inspect local state with `./build.sh status`, preview development revisions with `./build.sh update` and select them with `./build.sh update --apply`.
Keep the viewer revision under core’s control and review changed gitlinks before committing them.
Between releases, compatibility checks may exercise newer branches without committing pin changes.
Conduct releases on workspace release branches and commit non-sensitive progress and evidence references at meaningful checkpoints.
Keep candidate tags immutable and record subsequent vote and publication events in later commits.
Preserve release records before discarding the workspace.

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
3. Automate both stages through the workspace launcher and a fresh shared Maven repository for release verification.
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
