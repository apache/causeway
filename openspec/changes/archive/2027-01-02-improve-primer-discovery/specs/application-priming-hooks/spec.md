## ADDED Requirements

### Requirement: Discoverable guidance on data loading

The User Guide SHALL link to application priming from its navigation, introduction, domain entities, actions and events.
The chapter SHALL illustrate an N+1 query problem and explain when to use a primer, an ORM fetch strategy or an event subscriber.

#### Scenario: Investigating repeated queries

- **WHEN** a developer investigates lazy loading during action execution or Wicket page rendering
- **THEN** the guide shows how to preload related data in the current persistence context and verify the effect on queries

#### Scenario: Choosing a callback

- **WHEN** a developer considers an event subscriber for preloading
- **THEN** the guide distinguishes preloading from reacting to a business event
