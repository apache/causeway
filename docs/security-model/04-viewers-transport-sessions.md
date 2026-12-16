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
* Wicket's own request protections (AJAX call IDs / event response
  interception) apply to the Wicket UI; where the Spring Security
  integration (`security/spring`) is used, its CSRF protection applies as
  configured. _**needs confirmation** — enumerate the exact CSRF protection
  status per viewer for the published doc._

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

### Web Components viewers (HTMX / Vue)

* Use Spring Security with form login (login page, logout, and static assets
  are the only public paths) and **CSRF protection** enabled for mutating
  requests (custom matcher), see `HtmxSecmanSecurityConfiguration` /
  `VueSecmanSecurityConfiguration`.
* Static assets are served from the application origin under a **strict
  same-origin Content-Security-Policy** (no `unsafe-inline`/`unsafe-eval`,
  same-origin script/style/worker sources).

## Transport security

* **The framework does not enforce TLS, HTTPS-redirect, or HSTS.** Transport
  encryption is the operator's responsibility (reverse proxy, Keycloak, or
  Spring Boot SSL configuration). All credentials and session cookies are
  transmitted in clear text over HTTP. See [7](07-operational-responsibilities.md).

## CORS

* No CORS headers are configured by the framework by default; cross-origin
  browser requests to the API are not permitted unless the operator
  configures CORS. _**needs confirmation** — verify default CORS behavior
  for the Web Components viewers._

## Logout

* Logout is available to every authenticated user (explicitly exempted from
  permission checks in `AuthorizorSecman`) and invalidates the session.
  Keycloak logout additionally terminates the IdP session via the
  configured logout handler.