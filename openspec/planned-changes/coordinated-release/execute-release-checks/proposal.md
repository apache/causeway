# Run release checks and track evidence and approvals

[Coordinated release roadmap](../README.md) · Step 3i-b

## Why

A completed check only applies to the inputs it verified.
A release manager resuming work needs to know what is still valid, what must be repeated and which actions need approval.

## What changes

- Extend the [3i-a checklist](../track-release-progress/proposal.md) with `./build.sh release run <step-id>`.
  Resolve the operation and arguments from the release context, show the planned action and check prerequisites before execution.
  Keep dependency decisions, Git inspection, approvals and state transitions in the host CLI.
  Delegate deterministic build operations to the pinned image through the existing workspace verification commands.
- Start with source inspection and the existing core and combined viewer checks.
  Record automated completion only after successful execution and validation of the required evidence.
  Keep checkout verification separate from verification of the staged source ZIP and its signature.
  Retain guided manual steps for version changes, signing, staging, website work, voting, publication, Jira and announcements until their integrations are ready.
- Record relevant inputs for each outcome, including procedure revision, source commits, image digest and artifact identifiers as applicable.
  Before a candidate is frozen, mark affected checks and their dependent results stale when an input changes.
  Retain previous evidence and unrelated preparation.
  Once tagged or submitted for voting, require a new candidate for changed candidate inputs.
- Require explicit approval before external writes and a confirmed successful vote before publication.
  Record vote outcomes manually with evidence.
  On interruption or ambiguous results, explain how to check existing effects before retrying.
  Keep deployment credentials in [8b](../prepare-containerised-releases/proposal.md), release automation in [9](../coordinate-framework-and-app-releases/proposal.md) and service integrations in [9b](../integrate-release-services/proposal.md).

## Acceptance

Demonstrate that a failed viewer check leaves the successful core result visible and blocks dependent steps.
Change a core pin before tagging and show that both builds become stale while release consensus remains valid.
Show that a successful checkout build cannot satisfy staged artifact verification.
Simulate missing approval, failed voting and an interrupted operation without publishing or repeating an external action.
Confirm a frozen candidate retains its inputs and evidence when a replacement candidate is created.
