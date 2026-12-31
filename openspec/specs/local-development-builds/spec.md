# local-development-builds Specification

## Purpose

Build edited snapshots with Maven and IntelliJ for local use and downstream consumers.

## Requirements

### Requirement: Native development and snapshot installation

Core SHALL document native Maven bootstrap, tests, optional viewer selection, IntelliJ import and downstream use without requiring Docker or a workspace.

#### Scenario: Use an edited snapshot

- **WHEN** a developer bootstraps a standalone clone and runs Maven verify or install
- **THEN** Maven builds working sources, includes the viewer only by profile or marker and makes installed artifacts available to consumers using the same local repository
