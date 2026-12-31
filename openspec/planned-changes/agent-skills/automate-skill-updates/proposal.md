# Automate update PRs and upstream reconciliation

[Agent skills roadmap](../README.md) · Step 5 · apache/causeway-agent-skills and participating maintainers

## Why

An upstream OpenSpec refresh should preserve Causeway customisations and avoid repeated manual reconciliation across consumers.

## What changes

- Compare a selected upstream OpenSpec revision with the recorded baseline.
  Prepare a central review showing upstream changes, retained local workflow sections and any conflicts.
  Preserve Causeway-authored skills and test the result in Codex and Pi.
- After central review, reuse the deterministic sync procedure to propose file and lock updates in participating repositories.
  Target each consumer's active development branch, which may differ from its GitHub default.
  Use the [application rollout targets](../roll-out-shared-skills/proposal.md#4b-applications) until maintainers change them.
  For [causeway-site](../roll-out-shared-skills/proposal.md#4d-site-staging-and-production), prepare separate updates for `asf-staging` and `asf-site` and leave publication to the maintainers.
  Confirm available ASF permissions before choosing how PRs are created.
  Retain a documented manual path for repositories without automation.
- Skip unchanged repositories and report local conflicts to their maintainers.
  Leave merging and rollback under each consumer's control.

## Acceptance

Rehearse an upstream change that overlaps a local customisation and verify the conflict is visible.
Demonstrate a reviewable update, an unchanged consumer and a consumer with local modifications.
Repeat the run without creating duplicate PRs.
