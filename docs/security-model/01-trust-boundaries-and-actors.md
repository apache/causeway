# 1. Trust Boundaries and Actors

> **Status: DRAFT** — Apache Causeway Security Model. Part of the [overview](README.md).

```mermaid
flowchart LR
    subgraph UNTRUSTED[Untrusted]
        U[End users]
        A[Attackers]
        C[API clients]
    end
    PER[Operator perimeter - A3: TLS, WAF, rate limiting]
    subgraph HOST[Trusted host - A1]
        subgraph APP[Apache Causeway application]
            VW[Viewers: Web UI, RESTful API, Web Components]
            AN[Authentication - Authenticator SPI]
            AZ[Authorization - Authorizor SPI]
            DM[Application domain code - A4]
        end
        DB[(Database - trusted per A2)]
    end
    U --> PER
    A --> PER
    C --> PER
    PER --> VW
    VW --> AN
    AN --> AZ
    AZ --> DM
    DM --> DB
```

## What is in scope

Apache Causeway is a Java framework (built on Spring Boot) that dynamically
generates a representation of an operator's domain model as:

* a **web UI** (Wicket viewer, and the newer Web Components/HTMX/Vue viewers), and
* a **RESTful API** (Restful Objects viewer).

The framework provides the *security plumbing* (authentication SPI,
authorization SPI, session handling, per-feature access control). The deployed
application is also built from the operator's own domain entities, actions and
services. Consequences:

* Guarantees in this document apply to **framework behavior**.
* Behavior of **application domain code** is the app's own security concern;
  the framework cannot constrain what an action's business logic does once the
  caller is authorized to invoke it (see [3. Authorization](03-authorization.md)).

## Actors

| Actor | Trusted for |
|-------|-------------|
| **End user** | Nothing beyond the permissions explicitly granted. Authenticated end users are *not* trusted with access to domain features they have not been granted. |
| **Application administrator** (e.g. a user with SecMan administrative roles) | Full administration of the app's security data (users, roles, permissions) and, through their granted actions, any business behavior those actions implement. An admin is effectively trusted with full code-execution capability *within the app* (see [8](08-expected-behaviors-not-vulnerabilities.md)). |
| **Operator / application developer** | Trusted with everything the framework runs as: the JVM, the file system, outbound network access, the database, and all secrets in the application configuration. |
| **Database** | Trusted (see assumption A2). |

## Trust assumptions

* **A1 — Trusted host.** The framework assumes it runs on a host the operator
  trusts. Nothing is done to defend against an attacker with OS-level access
  to the running JVM (e.g. memory reads, classpath tampering, attach-tool
  code injection).
* **A2 — Trusted database.** The application is expected to be connected to a
  database the operator trusts. The framework does not validate or sanitize
  data read from persistence; data at rest is protected only by what the
  operator configures (see [5](05-data-at-rest-and-secrets.md)). SecMan user
  passwords are stored hashed (see [2](02-authentication.md)), but all other
  data is stored as-is.
* **A3 — Trusted perimeter.** Transport encryption (TLS), network-level
  protection (firewalls, reverse proxies) and availability protection
  (DDoS, rate limiting) are assumed to be provided by the operator's
  infrastructure (see [7](07-operational-responsibilities.md)).
* **A4 — Trusted application code.** The framework executes domain code
  (entities, services, repositories, mixins) supplied by the operator. That
  code has the same privileges as the framework itself.
* **A5 — Browsers.** Web clients are assumed to be standard browsers with
  JavaScript enabled; the Web UI is not designed to hide functionality from
  clients that ignore the UI and talk to endpoints directly. All enforcement
  is server-side; the UI merely hides what the user may not use.