# Wicket session continuity

## Purpose

Define when the Wicket viewer preserves or renews a session ID and how it handles invalid authentication.

## Requirements

### Requirement: Routine requests preserve an authenticated session

The Wicket viewer SHALL validate the interaction context on each request and SHALL preserve the session ID when continuing the same valid authentication.

#### Scenario: Overlapping requests before the first response arrives

- **GIVEN** a signed-in user with a valid session cookie
- **WHEN** a second request sends that cookie after the first request validates the session but before it sends response headers
- **THEN** both requests SHALL run as the same authenticated user
- **AND** the original authenticated cookie SHALL remain valid for a subsequent request

#### Scenario: External authentication supplies an equivalent context

- **WHEN** an external filter supplies a fresh context for the same continuing authentication on successive requests
- **THEN** the viewer SHALL accept each valid context without renewing the session ID

### Requirement: Authentication establishes a protected session

The viewer SHALL preserve session ID renewal when authenticating a user into an existing HTTP session.

#### Scenario: First authentication in a bound anonymous session

- **WHEN** a user signs in successfully through credentials or a validated external context in an existing anonymous session
- **THEN** the authenticated session SHALL have a different ID
- **AND** the former anonymous cookie alone SHALL NOT grant access to that session

#### Scenario: Explicit reauthentication

- **WHEN** an already signed-in user successfully submits credentials again
- **THEN** the session ID SHALL be renewed even for the same user

#### Scenario: External identity changes

- **WHEN** external authentication establishes a different authenticated principal in an existing session
- **THEN** the new principal SHALL receive a fresh session ID
- **AND** the previous session cookie alone SHALL NOT grant access as the new principal

### Requirement: Invalid authentication cannot resume an interaction

The viewer SHALL reject invalid contexts regardless of the Wicket signed-in flag and SHALL NOT initiate sign-in during invalidation.

#### Scenario: Authentication manager rejects a cached context

- **WHEN** the session is marked signed in but the authentication manager rejects the cached context
- **THEN** the viewer SHALL NOT open an interaction for that context

#### Scenario: Session ends

- **WHEN** a session expires or a user signs out and a request presents only the old cookie
- **THEN** the viewer SHALL NOT restore the previous authenticated interaction
