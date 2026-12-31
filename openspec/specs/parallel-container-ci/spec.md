# parallel-container-ci Specification

## Purpose

Keep workspace comparison jobs independent of the primary core pipelines.

## Requirements

### Requirement: Independent workspace comparisons

Core SHALL leave manual and scheduled comparisons to the workspace and preserve primary pipelines independently of viewer outcomes.

#### Scenario: Inspect hosted verification

- **WHEN** a contributor follows the CI instructions
- **THEN** the workspace provides separate core and combined results for pinned and current inputs without adding a core pull request check
