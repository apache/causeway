## Why

Developers investigating N+1 queries may have no reason to search for primers.
CAUSEWAY-4066 needs a path from a slow action or Wicket page to a concrete way of preloading data.

## What Changes

- Give the existing User Guide chapter a performance-oriented title and a worked invoice example.
- Explain when to use a primer, a fetch strategy or an event subscriber.
- Link the chapter from the introduction, entities, actions and events.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `application-priming-hooks` gains guidance on discovering and using primers.

## Impact

Only the User Guide and its OpenSpec documentation change.
