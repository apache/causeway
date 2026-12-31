# shared-agent-skills Specification

## Purpose

Maintain a traceable source of shared Causeway skills and standards while preserving each consuming repository’s local instructions.

## Requirements

### Requirement: Traceable shared skill source

The shared repository SHALL maintain skills and standards under `skills/` and `standards/` with documented provenance, licence information and a contribution procedure.

#### Scenario: Inspect the initial import

- **WHEN** a maintainer compares the seed with its documented Causeway revision
- **THEN** all nine skills, their supporting files and both standards match the recorded directories
- **AND** documentation distinguishes upstream metadata from local workflow additions and explains how to propose a shared fix

### Requirement: Consumer-owned project instructions

The shared files SHALL resolve their workflow references under a consumer's `.agents/` directory and defer project-specific verification to the consumer's `AGENTS.md`.

#### Scenario: Check the seed in an independent checkout

- **WHEN** the two directories are copied under `.agents/` alongside local project instructions
- **THEN** routed skills, skill resources and shared standard references resolve without core or harness symlinks
- **AND** the project's validation instructions and existing core installation remain unchanged
