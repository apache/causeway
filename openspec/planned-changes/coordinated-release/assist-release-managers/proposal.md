# Assist release managers with a workspace skill

[Coordinated release roadmap](../README.md) · Step 3j

## Why

A release manager needs help selecting the next action and supplying its arguments without memorising flags or relying on previous conversations.

## What changes

- Add `$causeway-release` under `.agents/skills/causeway-release/` in the workspace only.
  Keep the skill independent of shared skill updates.
- Read the [authoritative checklist](../track-release-progress/proposal.md) and persisted state through the same commands used by humans.
  Consume `status --json`, `next --json` and `explain --json` and defer [execution and approval checks](../execute-release-checks/proposal.md) to the CLI.
  Explain prerequisites, prompt only for missing information and show the resolved operation before execution.
- Guide manual actions, draft communications and record confirmed outcomes with evidence.
  Never infer a vote result or mark an unverified automated action complete.
  Require explicit approval for external writes and keep credentials out of agent context.

## Acceptance

Start a fresh agent session midway through a candidate and identify the same pending steps as the CLI.
Demonstrate a manual completion, a failed command and a resumed verification without re-entering release flags.
Run the equivalent flow without an agent.
