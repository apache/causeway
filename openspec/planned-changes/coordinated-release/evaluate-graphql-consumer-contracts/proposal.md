# Evaluate GraphQL consumer contract testing

[Coordinated release roadmap](../README.md) · Step 10 · Causeway and viewer-webcomponents

## Why

Scheduled builds detect incompatibilities but may give slow or indirect feedback on which GraphQL behaviour changed.

## What Changes

- Use observed integration failures to select representative viewer queries, mutations and access-control scenarios.
- Compare Pact with schema compatibility checks and executable GraphQL fixtures.
- Assess consumer-owned expectations, provider verification, version correlation and maintenance cost.
- Recommend adoption or deferral based on evidence while preserving independent core merges.

## Acceptance

Demonstrate detection of a known breaking change and acceptance of a compatible extension.
Record the trade-offs and any follow-up proposal without making Pact a release prerequisite.
