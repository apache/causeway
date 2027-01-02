## Context

The chapter explains registration and timing, but its title assumes the reader knows the API vocabulary.

## Goals / Non-Goals

Help readers recognise repeated lazy loads, choose an appropriate intervention and find the existing API example.
Runtime behaviour and the chapter URL stay unchanged.

## Decisions

Follow one invoice through approval and display.
Show how a repository query can initialise lazy associations in the current persistence context.
Use short contextual links in each chapter so the implementation stays in one place.

## Risks / Trade-offs

SQL counts depend on mappings and cache state.
State the example assumptions and explain how to check the effect with SQL logging.
