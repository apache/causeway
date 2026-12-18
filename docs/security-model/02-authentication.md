# 2. Authentication

> **Status: DRAFT** — Apache Causeway Security Model. Part of the [overview](README.md).

## Guarantee: all protected endpoints require a valid authentication

Every request to a protected endpoint must be authenticated before the request
reaches the domain model. The web UI redirects unauthenticated users to the
login page; the RESTful API returns `401` (see
[4. Viewers, transport and sessions](04-viewers-transport-sessions.md)).
Authentication is evaluated per request via the `Authenticator` SPI; there is
no mechanism by which an unauthenticated request can invoke a domain action or
read a domain object.

_**needs confirmation** — verify the full list of public endpoints per viewer
before publishing (see [8](08-expected-behaviors-not-vulnerabilities.md) for
the currently known public paths: login page, static assets, REST `/swagger`
and `/health`)._

## Mechanisms

Authentication is pluggable (`Authenticator` SPI); the most common
implementations:

| Mechanism | How it works | Intended use |
|-----------|--------------|--------------|
| **Spring Security** (`security/spring`) | Delegates entirely to Spring Security: form login, OAuth2/OIDC, SAML, etc., as configured by the application. Causeway maps the `Authentication` principal to its user memento. | Production; recommended for enterprise SSO scenarios. |
| **Keycloak** (`security/keycloak`) | OAuth2/OIDC client against a Keycloak realm; token validation via Spring Security OAuth2. Keycloak is the source of truth for identity. | Production SSO; Keycloak additionally provides the account management UI. |
| **SecMan local** (SecMan extension) | Username/password verified against `ApplicationUser` records persisted in the application's own database. | Production where no external IdP is used; SecMan users/roles/permissions are then all administered through the app itself. |
| **Bypass** (`security/bypass`) | No authentication; every request is accepted. | **Development and testing only. Must not be enabled in production.** See [7](07-operational-responsibilities.md). |
| **Simple** (`security/simple`) | In-memory user/role definitions. | Development and testing only. |

### SecMan local authentication

```mermaid
sequenceDiagram
    autonumber
    participant B as Browser
    participant V as Web UI
    participant AM as AuthenticationManager
    participant AU as Authenticator (SecMan local)
    participant DB as Application DB
    B->>V: request protected page (no session)
    V-->>B: redirect to login page
    B->>V: submit username + password
    V->>AM: authenticate(request)
    AM->>AU: authenticate(username, password)
    AU->>DB: load user by username
    DB-->>AU: user record with BCrypt hash
    AU->>AU: BCrypt.checkpw(password, hash)
    alt valid credentials and account unlocked
        AU-->>AM: authentication (user + roles)
        AM-->>V: InteractionContext bound to session
        V-->>B: page + session cookie
    else unknown user, wrong password, no password, or locked
        AU-->>AM: failure
        V-->>B: generic "Invalid username or password"
    end
```

* Passwords are stored **hashed**, never in clear text. Hashing uses
  password-stretched one-way hashes: BCrypt via the jBCrypt
  (`secman/encryption-jbcrypt`) or Spring (`secman/encryption-spring`)
  implementation.
* Login failure produces a **generic error message** ("Invalid username or
  password") whether the username does not exist, the password is wrong, or
  the account has no password set (`SecmanUserDetailsService`). The login
  flow does not disclose which usernames exist — see
  [8](08-expected-behaviors-not-vulnerabilities.md).
* Users can be **locked** in SecMan (`ApplicationUserStatus`); locked accounts
  are rejected at login. Locking is manual (by an administrator); the
  framework performs no automatic lockout.

### Brute-force protection

* **The framework provides no built-in brute-force or rate-limit protection**
  (no throttling, no exponential back-off, no automatic account lockout).
  _Guarantee: none. Operator responsibility._ Operators must provide throttling
  at the infrastructure level (reverse proxy, WAF, or the IdP — e.g. Keycloak
  brute-force detection) — see [7](07-operational-responsibilities.md).

### Development modes

* A single-user development mode exists (user `self`, role `default_role`,
  see `AuthenticationRequestSingleUser`).
* The Bypass module disables authentication entirely.
* Both are convenience features for local development and testing and must not
  be enabled in production.

## Session and credential handling (framework behavior)

* The framework does not log passwords or other credential material in its own
  logging. _**needs confirmation** — audit the log-on exception logger
  (`WebModuleLogOnExceptionLogger`) to confirm what it records on failed
  logins before publishing._
* Credentials are passed over whatever transport the operator configures; the
  framework does not enforce TLS (see [4](04-viewers-transport-sessions.md)).