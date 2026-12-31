# Roll out to other Causeway repositories

[Agent skills roadmap](../README.md) · Step 4 · Participating maintainers

## Why

Repositories have different build procedures and may adopt the common workflow at different times.

## What changes

- Invite HelloWorld, SimpleApp, Petclinic, ReferenceApp, build-image, workspace and Antora maintainers to adopt the pilot revision or a later reviewed revision.
- Record participation, local exceptions and the adoption PR for each repository.
  Keep generated publishing branches out of the rollout.
- Tailor each consumer's `AGENTS.md` to its own tools and checks.
  Preserve the normal clone and build experience for contributors who do not use agents.

## Acceptance

For each participating repository, verify skill discovery from a clean checkout, local validation guidance and a repeat sync with no changes.
Demonstrate that one repository can defer an update while another adopts it.
