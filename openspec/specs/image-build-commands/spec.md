# image-build-commands Specification

## Purpose

Describe the framework inputs required by the versioned image commands.

## Requirements

### Requirement: Core inputs for the build image

Core SHALL provide the optional viewer profile, viewer gitlink and scripts/ci/viewer-tests.list for combined image verification.

#### Scenario: Identify required viewer evidence

- **WHEN** the workspace supplies core and its selected viewer to the image
- **THEN** the image can use core’s reactor and required Node and Java test groups without a core launcher
