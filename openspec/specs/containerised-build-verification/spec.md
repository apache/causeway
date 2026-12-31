# containerised-build-verification Specification

## Purpose

Help contributors reproduce committed builds using the dedicated release workspace.

## Requirements

### Requirement: Workspace verification handoff

Core SHALL direct committed verification to the release workspace and carry no container launcher or image lock.

#### Scenario: Replay committed inputs

- **WHEN** a developer follows the guide for a published core commit
- **THEN** the workspace selects the reviewed image and can verify core alone or with its pinned viewer without using the development repository
