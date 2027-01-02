## ADDED Requirements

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

#### Scenario: Invalid credentials or account status

- **WHEN** the username is absent, the password is incorrect or the account is locked or passwordless
- **THEN** authentication fails and the host exposes the same invalid-credentials outcome for each case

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
