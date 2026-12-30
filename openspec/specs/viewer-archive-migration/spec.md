# viewer-archive-migration Specification

## Purpose

Help maintainers locate transferred viewer archives and verify which records Causeway must retain.

## Requirements

### Requirement: Archive ownership and transfer

Causeway SHALL retain mixed evidence, trace relocated records to their sources and remove only verified viewer-owned archives.

#### Scenario: Classify historical changes

- **WHEN** a maintainer compares archived deltas with transferred capabilities
- **THEN** the inventory records exclusive and mixed decisions and explains additional candidates

#### Scenario: Transfer a verified archive

- **WHEN** the viewer has a matching tree for every selected record
- **THEN** Causeway retains all mixed records and unrelated history and links relocated records to their viewer destination
- **AND** the transfer procedure explains how to repeat the checks for another repository
