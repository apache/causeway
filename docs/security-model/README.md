# Apache Causeway — Security Model

> **Status: DRAFT** — prepared for PMC review. Once approved, this content
> should be published on the project website / documentation site, in the same
> place as (or linked from) the information explaining how to report security
> issues, per the [ASF guidance on documenting your security model](https://cwiki.apache.org/confluence/spaces/SECURITY/pages/308153000/Documenting+your+security+model).

This document describes the **assumptions and guarantees** Apache Causeway makes
with respect to security. It is intended for:

* **Operators** deploying apps built with Causeway, to understand what to expect
  from the framework security-wise and what they must provide themselves.
* **Security researchers** reporting potential issues, to help determine whether
  described behavior is a legitimate vulnerability or expected, documented
  behavior (see [Expected behaviors — not vulnerabilities](08-expected-behaviors-not-vulnerabilities.md)).

Apache Causeway is a *framework*, not a standalone product: it is embedded in a
Spring Boot application that is also built from the operator's own domain code.
The security model therefore distinguishes guarantees made **by the framework**
from responsibilities that remain with the **application** and with the
**operator**.

The following diagram orients the reader; each numbered document covers one
area in depth.

```mermaid
flowchart LR
    subgraph UNTRUSTED[Untrusted clients]
        U[End users - browser]
        C[API clients]
    end
    P[Operator perimeter: TLS, WAF, throttling]
    subgraph APP[Apache Causeway application on a trusted host]
        V[Viewers: Web UI + RESTful API]
        FW[Framework security: authentication + authorization SPIs]
        D[Application domain code]
    end
    DB[(Trusted database)]
    U --> P
    C --> P
    P --> V
    V --> FW
    FW --> D
    D --> DB
```

## Contents

| # | Document | Covers |
|---|----------|--------|
| 1 | [Trust boundaries and actors](01-trust-boundaries-and-actors.md) | What is in scope, who is trusted, trust assumptions |
| 2 | [Authentication](02-authentication.md) | Authenticator SPI, mechanisms, password storage, brute force |
| 3 | [Authorization](03-authorization.md) | Authorizor SPI, SecMan permissions, enforcement points, admin power |
| 4 | [Viewers, transport and sessions](04-viewers-transport-sessions.md) | Web UI, RESTful API, Web Components viewer, TLS, CSRF, CORS |
| 5 | [Data at rest and secrets](05-data-at-rest-and-secrets.md) | Database trust, encryption, password hashing, secret management |
| 6 | [Logging and information disclosure](06-logging-and-information-disclosure.md) | Log safety, error pages, version and metamodel disclosure |
| 7 | [Operational responsibilities](07-operational-responsibilities.md) | Checklist of what the operator must provide |
| 8 | [Expected behaviors — not vulnerabilities](08-expected-behaviors-not-vulnerabilities.md) | Behaviors that are by design, for triage purposes |

## How to report a security issue

Security issues should be reported **privately** to the ASF Security Team, in
accordance with the [Apache Software Foundation's security reporting
guidelines](https://www.apache.org/security/). Do not report security
vulnerabilities via public GitHub issues.

* **Current channel** (verified against the
  [ASF project security listing](https://security.apache.org/projects/)):
  Apache Causeway is registered under the general ASF security address,
  **`security@apache.org`** (with "Causeway" in the subject line), and has an
  experimental advisories page at
  [`security.apache.org/projects/causeway/`](https://security.apache.org/projects/causeway/).
* **No project-specific channel exists yet**: the repository has no
  `SECURITY.md`, and neither `.asf.yaml`, the repository README, nor the
  project website defines a dedicated address such as
  `security@causeway.apache.org`. Whether to create a project-specific
  private security list (as, for example, Apache Airflow and Apache Tomcat
  do) is an _open question for the PMC_; if decided, this section and the
  ASF project listing must be updated to the new address.
* Once published, this document should be linked from the project website in
  the same place as the reporting instructions, and a link to it can then be
  added to the ASF project listing as the project's "Security model".

## How to read this draft

* Code references (e.g. `AuthorizorSecman`, `WebModuleRestfulObjects`) identify
  the framework component that implements a guarantee, so reviewers can verify
  each claim.