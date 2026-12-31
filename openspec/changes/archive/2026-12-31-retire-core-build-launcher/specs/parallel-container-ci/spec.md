## ADDED Requirements

### Requirement: Independent workspace comparisons

Core SHALL leave manual and scheduled comparisons to the workspace and preserve primary pipelines independently of viewer outcomes.

#### Scenario: Inspect hosted verification

- **WHEN** a contributor follows the CI instructions
- **THEN** the workspace provides separate core and combined results for pinned and current inputs without adding a core pull request check

## REMOVED Requirements

### Requirement: Optional hosted verification

**Reason**: Core no longer hosts the container launcher or parallel verification workflow.
**Migration**: Use native Maven for development and apache/causeway-workspace for committed verification.

### Requirement: Comparable run evidence

**Reason**: Core no longer hosts the container launcher or parallel verification workflow.
**Migration**: Use native Maven for development and apache/causeway-workspace for committed verification.
