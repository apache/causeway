# SecMan Spring form authentication bridge

## Purpose

Define how applications opt into Spring Security authentication with local SecMan accounts and how the HTMX and Vue hosts use the authenticated identity.

## Requirements

### Requirement: Independent opt-in authentication

Causeway SHALL build and manage the SecMan Spring authentication extension independently of viewer selection and activate its authentication beans only through explicit configuration.

#### Scenario: Application has no viewer

- **WHEN** the framework builds without the viewer checkout and an application imports the BOM
- **THEN** the versionless dependency on `org.apache.causeway.extensions:causeway-extensions-secman-authentication-spring` resolves at the framework version
- **AND** importing the extension with configured SecMan persistence and encoding provides a Spring authentication provider without any viewer, route, login page or security filter chain contributed by the extension

#### Scenario: Application keeps its existing authentication

- **WHEN** an application omits the extension import even with the library on its classpath
- **THEN** no bridge user-details service, provider or converter is registered
- **AND** existing bypass, Wicket, bearer, pre-authentication or custom provider behaviour is unchanged

### Requirement: Local SecMan credentials and account status

The extension SHALL load local users in a controlled anonymous interaction and authenticate using the configured SecMan password encoder.

#### Scenario: Valid unlocked account

- **WHEN** an unlocked local user supplies the matching password
- **THEN** the Spring provider authenticates the user and captures the required profile within the interaction

#### Scenario: Provider rejects invalid credentials

- **WHEN** the username is absent, the password is incorrect for an unlocked account or the account has no local password
- **THEN** the Spring DAO provider rejects authentication with `BadCredentialsException`

#### Scenario: Provider rejects a locked account

- **WHEN** a locked local account with a stored password submits the correct password
- **THEN** the Spring DAO provider rejects authentication with `LockedException`

#### Scenario: Host conceals the reason for login failure

- **WHEN** a login fails due to an unknown username, an incorrect password, a locked account or a missing local password
- **THEN** the host SHALL return the same public failure response for all four cases without exposing the exception or its message

#### Scenario: Interaction or repository failure

- **WHEN** the interaction or configured repository fails during lookup
- **THEN** access is denied without exposing account data, credentials or internal exception details to the client

### Requirement: Causeway identity and credential lifetime

The authenticated principal SHALL support serialization and credential erasure and preserve the SecMan profile in the Causeway user context.

#### Scenario: Authenticated request

- **WHEN** Spring authentication is converted to a Causeway `UserMemento`
- **THEN** the username, effective roles, tenancy path, language, number and time locales reflect the authenticated account
- **AND** conversion needs no second unscoped repository lookup and preserves SecMan authorization

#### Scenario: Session retention

- **WHEN** Spring completes authentication and the principal is retained or serialized
- **THEN** neither plaintext nor encoded passwords remain in the retained principal, serialized data or diagnostic output

### Requirement: Existing viewer compatibility

The pinned HTMX and Vue SecMan integrations SHALL consume the framework extension through their existing host entry points and retain their separate browser policies.

#### Scenario: Secured applications migrate

- **WHEN** each secured Petclinic application runs with the new extension
- **THEN** login, saved route restoration, session migration, CSRF protection, authenticated GraphQL interaction and logout retain their existing outcomes
- **AND** the Vue context endpoint and HTMX shell remain owned by their respective integrations

#### Scenario: Clean viewer builds

- **WHEN** the viewer builds standalone against its identified framework revision and in the combined reactor
- **THEN** both hosts resolve the extension without the retired viewer bridge or duplicate authentication beans
- **AND** the moved authentication tests run in the framework and the host tests run in the viewer
