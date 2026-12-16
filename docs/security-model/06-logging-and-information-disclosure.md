# 6. Logging and Information Disclosure

> **Status: DRAFT** — Apache Causeway Security Model. Part of the [overview](README.md).

## Logs are not intended to be safe for public exposure

* Framework logs (and, especially, application logs) **may contain
  user-supplied domain data, usernames, and interaction details**. For
  example, the framework records log-on exceptions, and optional extensions
  (Execution Log, Command Log, Audit Trail) persist — in the application
  database — detailed records of what user changed which property on which
  object, including values.
* **Guarantee: none.** Log output is not scrubbed of sensitive content.
  Operators must restrict access to application logs and to the audit/
  execution log data to roles that are trusted with that data (see
  [7](07-operational-responsibilities.md)).
* The framework itself does not log passwords or credential material.
  _**needs confirmation** — verify what `WebModuleLogOnExceptionLogger` and
  the interaction-logging infrastructure record on authentication failures._
* **Application code can log anything**, including sensitive domain data; the
  safety of log content for end users is therefore fundamentally an
  application concern, not a framework guarantee.

```mermaid
flowchart LR
    subgraph ORIG[Origins]
        FD[User-supplied domain data]
        UA[Usernames, interactions, login events]
    end
    LOG[Application log files - not scrubbed]
    AUD[("Audit / Execution / Command log records in DB")]
    TR[Trusted operators: access restricted by operator]
    FD --> LOG
    UA --> LOG
    FD --> AUD
    LOG --> TR
    AUD -->|protected by application permissions| TR
```

## Error messages and pages

* Authentication failures use a generic message (see
  [2](02-authentication.md)).
* Domain-level errors surfaced in the UI/REST responses are shown to users who
  are authorized for the failing feature; the details shown depend on the
  application's error handling configuration.
  _**needs confirmation** — document exactly what information (exception
  class/message, stack trace) is exposed to users on error in production
  mode vs. development mode for each viewer._

## Version disclosure

* The application is branded as "Apache Causeway" in the UI, and the deployed
  framework version may be discoverable (UI, documentation pages, and — for
  the RESTful API — API metadata endpoints).
* **Determining the deployed version from the outside is not considered a
  vulnerability.** Operators must not rely on version obscurity; see
  [8](08-expected-behaviors-not-vulnerabilities.md).

## Metamodel and API structure disclosure

* The dynamic nature of the framework means the **metamodel (which entities,
  actions, properties exist) is exposed to users** — in the UI to whatever
  extent they have viewing permissions, and via the RESTful API to
  authenticated callers.
* The REST API's **Swagger documentation endpoint is public by design** (see
  [4](04-viewers-transport-sessions.md)). That means an unauthenticated
  attacker can learn the API structure and, consequently, the shape of the
  domain model, without holding an account. This is intended for API
  discoverability and is not a vulnerability. _**needs confirmation** — the
  PMC may wish to make the Swagger endpoint's exposure configurable and to
  state that explicitly._