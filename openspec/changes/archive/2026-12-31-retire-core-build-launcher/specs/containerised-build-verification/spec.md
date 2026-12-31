## ADDED Requirements

### Requirement: Workspace verification handoff

Core SHALL direct committed verification to the release workspace and carry no container launcher or image lock.

#### Scenario: Replay committed inputs

- **WHEN** a developer follows the guide for a published core commit
- **THEN** the workspace selects the reviewed image and can verify core alone or with its pinned viewer without using the development repository

## REMOVED Requirements

### Requirement: Repeatable image selection

**Reason**: Core no longer hosts the container launcher or parallel verification workflow.
**Migration**: Use native Maven for development and apache/causeway-workspace for committed verification.

### Requirement: Explicit reactor selection

**Reason**: Core no longer hosts the container launcher or parallel verification workflow.
**Migration**: Use native Maven for development and apache/causeway-workspace for committed verification.

### Requirement: Isolated verification

**Reason**: Core no longer hosts the container launcher or parallel verification workflow.
**Migration**: Use native Maven for development and apache/causeway-workspace for committed verification.
