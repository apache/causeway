## Context

Core commit `bd3abfa79e3634bd827080e2f7d7e6a5062b033f` last changed the two source directories.
They match the roadmap baseline `8f6c5ec44ea`.
The destination starts with an unborn main branch.

## Goals / Non-Goals

Make the initial import reproducible and usable in the consumer layout.
Keep core's installed copies and harness configuration intact.
Defer installers, locks, distribution and live harness discovery tests to later steps.

## Decisions

Export the committed trees without rewriting front matter or removing auxiliary files.
Use ordinary directories at the shared repository root so a future synchroniser can copy each under `.agents/`.
Document the difference between declared generator metadata and the locally available CLI.
Keep build and test commands in each consumer's own `AGENTS.md`.
Check portability in a temporary fixture outside the source checkout so unresolved references cannot fall back to core.

## Risks / Trade-offs

An exact initial copy retains Causeway examples.
Explain how a tooling repository can select its own checks instead of prescribing a framework build.
Future changes will deliberately diverge from this baseline, so use exact tree comparisons for the seed only.
