# Establish the shared source

[Agent skills roadmap](../README.md) · Step 1 · apache/causeway-agent-skills

## Why

The customised OpenSpec workflow currently lives in core.
A common source lets maintainers review a workflow change once before offering it to other repositories.

## What changes

- Seed `skills/` from the nine [core skills](../../../../.agents/skills/) and `standards/` from the [workflow and commit conventions](../../../../.agents/standards/).
- Record the originating core revision, known OpenSpec provenance and local customisations, including `openspec-oneshot` and `openspec-review`.
  Preserve applicable licences and attribution and provide README, LICENSE and NOTICE files.
- Check references to `AGENTS.md` and `.agents/standards/` in the consuming layout.
  Identify assumptions specific to core and delegate local validation commands to the consumer.
- Keep the current core copies usable throughout the transition.

## Acceptance

Account for all nine skills and both standards against the recorded baseline.
Resolve every shared reference in a sample consumer and document how to propose a shared fix.
