# 2. Authentication

> **Status: DRAFT** — Apache Causeway Security Model. Part of the [overview](README.md).

## Guarantee: all protected endpoints require a valid authentication

Every request to a protected endpoint must be authenticated before the request
reaches the domain model. The web UI redirects unauthenticated users to the
login page; the RESTful API returns `401` (see
[4. Viewers, transport and sessions](04-viewers-transport-sessions.md)).
Authentication is evaluated per request via the `Authenticator` SPI; there is
no mechanism by which an unauthenticated request can invoke a domain action or
read a domain object (the single caveat — the GraphQL viewer's anonymous
execution when no fallback user is configured — is covered by the
[public endpoints](#public-endpoints-verified-per-viewer) notes below and by
[3. Authorization](03-authorization.md)).

### Public endpoints (verified per viewer)

The complete list of paths reachable **without** authentication in a default
configuration — every other path requires a valid authentication:

| Viewer (default base path) | Public paths | Serves |
|----------------------------|--------------|--------|
| **Wicket** (`/wicket`) | `/wicket/signin`; the self-service account pages `/wicket/signup`, `/wicket/signup/verify`, `/wicket/password/reset`; `/wicket/logout`; Wicket's own static resources (JS/CSS/images, webjars) | The sign-in page, the self-service account pages and static resources. |
| **RestfulObjects** (`/restful`) | `/restful/swagger/{private,prototyping,public}`, `/restful/health` | The OpenAPI spec (generated for the anonymous user) and the health status; everything else under the API path without a valid authentication is rejected with `401` (default strategy: HTTP Basic). |
| **Web Components — HTMX** (`/htmx`) | `/htmx/login` (GET and POST), `/htmx/login.css`, `/causeway-htmx/**`, `/causeway-webcomponents/**`, `/webjars/htmx.org/**` (plus a configured application stylesheet, if any) | The login form and static viewer assets; all other requests under the viewer base path and the GraphQL endpoint require authentication. |
| **Web Components — Vue** (`/vue`) | `/vue/login` (GET and POST), `/vue/login.css`, `/vue/assets/**`, `/causeway-webcomponents/**`, `/webjars/font-awesome/**` | The login form and static viewer assets; all other requests under the viewer base path and the GraphQL endpoint require authentication. |
| **Spring Boot Actuator** (any web app) | `/actuator/health` | Health status for load balancers and orchestration (Spring Boot default: only `health` is web-exposed and readable without authentication). |

Notes (from the code audit):

* **Wicket.** All content pages (`HomePage`, `DomainObjectPage`,
  `StandaloneCollectionPage`, `ValuePage`, `VoidReturnPage`, `ErrorPage`)
  are annotated `@AuthorizeInstantiation(AUTHORIZED_USER_ROLE)`; the Wicket
  application extends `AuthenticatedWebApplication` (wicket-auth-roles),
  whose role authorization strategy redirects unauthenticated requests for
  those pages to the sign-in page. The account-management pages listed above
  deliberately carry no such annotation — sign-up and password reset must be
  reachable before login (both can be switched off via the
  `suppress-signup` / `suppress-password-reset` viewer settings).
* **RestfulObjects.** The pass-thru list is exactly `{base-path}/swagger` and
  `{base-path}/health` (prefix match, configured by
  `WebModuleRestfulObjects`); the swagger endpoints are generated via
  `callAnonymous`, the health endpoint by `HealthResource`.
* **GraphQL.** The GraphQL viewer registers no HTTP authentication of its
  own; the identity a query runs as is resolved through the
  `UserMementoProvider` SPI. The default implementation uses the configured
  fallback user
  (`causeway.viewer.graphql.authentication.fallback.username`) — the same
  identity for every user — or, if none is set, the **anonymous** user (the
  framework does not propagate the Web Components' logged-in principal). The
  effective protection is therefore the authorization layer
  ([3](03-authorization.md)), which grants nothing to the anonymous user
  unless the application explicitly does so. When paired with the Web
  Components (HTMX / Vue) SecMan modules, the `/graphql` endpoint is
  additionally protected by their Spring Security chain. The optional
  GraphiQL UI (`spring.graphql.graphiql.enabled`) is disabled by default
  (it is enabled in the sample applications).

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

* The framework does not log passwords or other credential material in its
  own logging. A failed SecMan login (unknown user, wrong password, locked
  account, or missing username) is rejected silently — the only log
  statement on the SecMan login path is `login failed: username is null`,
  which records no value — and neither the Wicket sign-in page, the web
  components authentication bridge, nor the RestfulObjects `401` path emits
  any log on login failure.
  The one exception-logging facility, `WebModuleLogOnExceptionLogger`
  (`CausewayLogOnExceptionFilter`, registered on all protected paths), logs
  the exception class, request URL with query string, and stack trace when
  a protected request *throws* an exception (it exists to diagnose client
  aborts and similar I/O failures). It never inspects the request body, so
  POSTed credentials are not recorded; and a failed login produces a `401`
  or a form error rather than an exception, so it is not triggered by a
  bad password in the first place.
* Credentials are passed over whatever transport the operator configures; the
  framework does not enforce TLS (see [4](04-viewers-transport-sessions.md)).