# Integrate Jira and external release services

[Coordinated release roadmap](../README.md) · Step 9b

## Why

Reduce repetitive external work while preserving the checklist, approvals and manual fallback.

## What changes

- Start with read-only Jira queries for release tickets, unresolved issues and release notes.
  Evaluate the existing [release notes script](../../../../scripts/jira-release-notes.sh).
- Introduce explicitly approved operations for creating the next release ticket, marking a version released and closing selected issues.
  Preview exact targets and verify current external state before retrying.
- Use operation-specific credentials from [8b](../prepare-containerised-releases/proposal.md).
  Record non-sensitive identifiers and outcomes through the [3i-a checklist](../track-release-progress/proposal.md) using [3i-b approval and recovery rules](../execute-release-checks/proposal.md).
  Extend to other services only as separately reviewed steps.

## Acceptance

Use fixtures to rehearse read-only inspection, denied approval, partial success and retry without duplicate changes.
Demonstrate manual completion when the service is unavailable.
