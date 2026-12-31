## ADDED Requirements

### Requirement: Native development and snapshot installation

Core SHALL document native Maven bootstrap, tests, optional viewer selection, IntelliJ import and downstream use without requiring Docker or a workspace.

#### Scenario: Use an edited snapshot

- **WHEN** a developer bootstraps a standalone clone and runs Maven verify or install
- **THEN** Maven builds working sources, includes the viewer only by profile or marker and makes installed artifacts available to consumers using the same local repository

## REMOVED Requirements

### Requirement: Install a selected working tree

**Reason**: Core no longer hosts the container launcher or parallel verification workflow.
**Migration**: Use native Maven for development and apache/causeway-workspace for committed verification.

### Requirement: Reusable development artifacts

**Reason**: Core no longer hosts the container launcher or parallel verification workflow.
**Migration**: Use native Maven for development and apache/causeway-workspace for committed verification.

### Requirement: Local build guidance

**Reason**: Core no longer hosts the container launcher or parallel verification workflow.
**Migration**: Use native Maven for development and apache/causeway-workspace for committed verification.
