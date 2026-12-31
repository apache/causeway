## ADDED Requirements

### Requirement: Core inputs for the build image

Core SHALL provide the optional viewer profile, viewer gitlink and scripts/ci/viewer-tests.list for combined image verification.

#### Scenario: Identify required viewer evidence

- **WHEN** the workspace supplies core and its selected viewer to the image
- **THEN** the image can use core’s reactor and required Node and Java test groups without a core launcher

## REMOVED Requirements

### Requirement: Versioned image commands

**Reason**: Core no longer hosts the container launcher or parallel verification workflow.
**Migration**: Use native Maven for development and apache/causeway-workspace for committed verification.

### Requirement: Isolated input handling

**Reason**: Core no longer hosts the container launcher or parallel verification workflow.
**Migration**: Use native Maven for development and apache/causeway-workspace for committed verification.

### Requirement: Observable build outcomes

**Reason**: Core no longer hosts the container launcher or parallel verification workflow.
**Migration**: Use native Maven for development and apache/causeway-workspace for committed verification.
