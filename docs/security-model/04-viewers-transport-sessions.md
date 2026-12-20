# 4. Viewers, Transport and Sessions

> **Status: DRAFT** — Apache Causeway Security Model. Part of the [overview](README.md).

## Guarantee: per-viewer protection of endpoints

```mermaid
flowchart LR
    B[Browser user] -->|valid session| W[Web UI: Wicket, HTMX, Vue]
    B -.->|no session| L[Login page]
    API[API client] -->|valid session or HTTP Basic| R[RESTful API endpoints]
    API -.->|no/invalid credentials| X[401 Unauthorized]
    W --> D[Domain model: per-feature authorization on every access]
    R --> D
    subgraph PUB[Deliberately public]
        L[Login page + static assets]
        S[GET /swagger]
        H[GET /health]
    end
```

### Web UI (Wicket viewer)

* Unauthenticated requests are redirected to the login page; every other page
  requires a valid, authenticated session.
* The session is server-side (Spring Boot / servlet container session
  management, as configured by the application). Session-cookie hardening
  (`HttpOnly`, `Secure`, `SameSite`) follows the Spring Boot / container
  defaults and the operator's configuration — **the framework does not itself
  enforce these flags**; the operator must ensure them in production (see
  [7](07-operational-responsibilities.md)).
* **CSRF protection is provided by Wicket itself.** The viewer sets no
  `wicket.security.csrf.*` property, so Wicket 11's built-in CSRF prevention
  (the `check-token` strategy, default since Wicket 9) applies: the server
  embeds a per-session token in page requests and validates it on every page
  request (form submissions and Ajax callbacks alike); a request without a
  valid token is rejected. This complements Wicket's stateful request
  handling (component-scoped event responses).
* Where the Spring Security integration (`security/spring`) is also present,
  the framework **disables Spring's `CsrfFilter` by default**:
  `CausewayModuleSecuritySpring#disableCsrf()` reprograms every registered
  filter with a matcher that never matches, so that Wicket's own token flow
  is not bypassed or duplicated. Setting
  `causeway.security.spring.allow-csrf-filters=true` (EXPERIMENTAL) keeps the
  Spring filter; Wicket compatibility with that mode has **not yet been
  established** (planned change: `csrf-safe-viewer-coexistence`).

### RESTful API (Restful Objects viewer)

* **All endpoints under the API path are protected** by default
  (`WebModuleRestfulObjects` registers the entire API path as protected;
  a missing/invalid session or credentials yields `401`).
* Authentication strategy is configurable: the standard strategy reuses the
  **browser session cookie**; an alternative **HTTP Basic** strategy can be
  configured for API clients.
* **Public (unauthenticated) API endpoints:** `GET .../swagger` (API
  documentation) and `GET .../health` (health check) are deliberately
  exposed (`passThru` list). The metamodel and all domain data endpoints are
  *not* public. See
  [8](08-expected-behaviors-not-vulnerabilities.md).
* **No CSRF token flow:** this viewer issues and validates no CSRF tokens;
  endpoints are protected by the session cookie / HTTP Basic authentication
  (else `401`) plus per-feature authorization. Where Spring Security is
  configured, the framework default applies (its `CsrfFilter` is disabled
  unless `causeway.security.spring.allow-csrf-filters=true`).

### Web Components viewers (HTMX / Vue)

* Use Spring Security with form login (login page, logout, and static assets
  are the only public paths) and **CSRF protection** enabled for mutating
  requests (custom matcher), see `HtmxSecmanSecurityConfiguration` /
  `VueSecmanSecurityConfiguration`.
* This CSRF protection **requires** `causeway.security.spring.allow-csrf-filters=true`;
  the startup validators (`HtmxSecmanSecurityValidator` /
  `VueSecmanSecurityValidator`) throw `IllegalStateException` otherwise,
  because the framework default disables Spring's `CsrfFilter` (see above).
* Static assets are served from the application origin under a **strict
  same-origin Content-Security-Policy** (no `unsafe-inline`/`unsafe-eval`,
  same-origin script/style/worker sources).

### CSRF protection per viewer

| Viewer | CSRF enforcement |
|---|---|
| Wicket | Wicket 11 built-in `check-token` prevention (default, not overridden anywhere in the framework); Spring `CsrfFilter` disabled by the framework default |
| RestfulObjects | No token flow (session / HTTP Basic auth, `401`); Spring `CsrfFilter` disabled by the framework default |
| HTMX / Vue | Spring Security CSRF filter with custom matcher; requires the `allow-csrf-filters=true` opt-in, validated at startup |

## Transport security

* **The framework does not enforce TLS, HTTPS-redirect, or HSTS.** Transport
  encryption is the operator's responsibility (reverse proxy, Keycloak, or
  Spring Boot SSL configuration). All credentials and session cookies are
  transmitted in clear text over HTTP. See [7](07-operational-responsibilities.md).

## CORS

* **The framework configures no CORS headers by default, for any viewer**:
  the Wicket, RestfulObjects and GraphQL viewer modules contain no CORS
  filter or configuration, and the Web Components (HTMX / Vue) Spring
  Security chains never enable Spring Security's CORS support (disabled by
  default unless explicitly configured). Cross-origin browser requests are
  therefore not permitted unless the operator adds CORS configuration.
* The Web Components viewers are designed for **same-origin deployment**
  (the frontends fetch with `credentials: 'same-origin'`); their
  documentation states that cross-origin usage requires explicit CORS
  configuration plus a custom executor where credentials or CSRF handling
  are needed.
* The GraphQL endpoint supports Spring Boot's standard `spring.graphql.cors.*`
  properties (the viewer module enables `GraphQlCorsProperties`). Their
  defaults are empty — with no `allowed-origins` configured, Spring Boot
  applies no `CorsConfiguration` at all — so the GraphQL endpoint emits
  **no** `Access-Control-Allow-Origin` header unless the operator
  configures it.
* An optional **CORS extension** for the RestfulObjects API
  (`causeway-extensions-cors`) exists. It is *not* on the default classpath;
  when an application adds the dependency, `CausewayModuleExtCors` registers
  a `CorsFilter` on the RO base path driven by `causeway.extensions.cors.*`.
  **Caution**: its defaults are permissive — `allowed-origins=*` and
  `allowed-methods=GET,PUT,DELETE,POST,OPTIONS` (with `allow-credentials=false`)
  — so operators enabling the extension must restrict `allowed-origins` in
  production.

## Logout

* Logout is available to every authenticated user (explicitly exempted from
  permission checks in `AuthorizorSecman`) and invalidates the session.
  Keycloak logout additionally terminates the IdP session via the
  configured logout handler.