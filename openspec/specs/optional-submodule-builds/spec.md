# optional-submodule-builds Specification

## Purpose

Keep core builds independent of optional checkouts and allow contributors to select the webcomponents viewer explicitly or persistently.

## Requirements

### Requirement: Independent checkout and build selection

The framework SHALL retain its existing default and module-all reactor membership when the viewer is unselected, irrespective of which optional repositories are present.
Maven SHALL NOT fetch Git repositories or aggregate the four external applications.

#### Scenario: Core checkout without optional sources

- **WHEN** a contributor runs the default root build without optional sources or activation
- **THEN** Maven selects the existing core reactor without requiring the viewer or apps

#### Scenario: Populated checkout without viewer selection

- **WHEN** all optional paths are populated and the contributor sets only `-Dmodule-all`
- **THEN** Maven retains Antora and regression tests without selecting the viewer or external apps

#### Scenario: Application markers exist

- **WHEN** any reserved application markers exist during a framework build
- **THEN** no external application enters the framework reactor

### Requirement: Explicit or persistent viewer selection

The root reactor SHALL include the viewer aggregator exactly once when the contributor selects `-Pviewer-webcomponents`, creates the ignored file `.build/viewer-webcomponents`, or uses both.

#### Scenario: Local development

- **WHEN** the viewer is present and the developer creates the marker
- **THEN** an ordinary root build selects the viewer and its declared modules
- **AND** removing the marker restores the default selection on the next ordinary build

#### Scenario: Explicit activation in CI

- **WHEN** the viewer is present and CI supplies the profile without a marker
- **THEN** the reactor includes the viewer once alongside the default framework modules

#### Scenario: Combined activation

- **WHEN** the viewer is present and both activation methods are used with `-Dmodule-all`
- **THEN** Maven includes the viewer exactly once alongside the existing module-all selection

#### Scenario: Selected checkout is missing

- **WHEN** either activation method selects a viewer whose POM is absent
- **THEN** Maven fails with a diagnostic identifying the missing viewer path
- **AND** the build guide explains how to restore the sources for the applicable checkout layout

### Requirement: Contributor checkout guidance

The contributor guide SHALL identify the five planned direct submodule paths and public HTTPS URLs, distinguish migrated paths from future ones and explain pinned checkout maintenance.

#### Scenario: Work on one migrated component

- **WHEN** a contributor follows the instructions for a single migrated path
- **THEN** they can initialise just its recorded revision, verify the pin and create a working branch from the detached checkout
- **AND** the instructions cover making the child revision available upstream before submitting its parent pin update
