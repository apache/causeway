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
* The framework itself does not log passwords or credential material
  (verified). An authentication failure produces **no log entry at all**: the
  Wicket sign-in redirect, the RestfulObjects `401`/BASIC challenge, the
  SecMan failure, and the Web Components authentication-failure handlers all
  emit nothing containing user information (the only log statements on the
  authentication-failure paths are parameterless: SecMan's `login failed:
  username is null`, and Wicket's `session was not opened (because not
  authenticated)`). The only exception-logging facility,
  `CausewayLogOnExceptionFilter` (registered last on all protected paths),
  fires only when a protected request *throws*: it logs the exception class
  name, the request URL including query string, and the stack trace, then
  rethrows. It never inspects the request body, and a failed login produces a
  `401` or a form error rather than an exception, so it is not triggered by
  bad credentials; see [2](02-authentication.md) (session and credential
  handling) for the full detail.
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
  are authorized for the failing feature. What exactly is exposed, per viewer
  (verified — **there is no production-vs-development distinction**; the
  framework does not gate any of this on `isProduction()`):
    * **Wicket** — an unhandled exception renders the `ErrorPage` (for
      signed-in users; unauthenticated users get the same panel on the
      sign-in page). It always shows the exception's main message (the
      recognized text when an `ExceptionRecognizer` matches, otherwise the
      exception's own message). The **full stack trace of the entire causal
      chain** (exception class names, messages, and every stack frame
      `Class#method(File:line)`) is shown as well — unless the exception is an
      authorization exception or is recognized (e.g. expired page, missing
      bookmark), or the application's `ErrorReportingService` reports a
      ticket whose stack-trace policy is `HIDE`.
    * **RestfulObjects** — the error body is JSON `{httpStatusCode, message,
      detail}` where `message` is the exception message (the recoverable
      exception's, if any). `detail` — for every status except `200` and
      `404` — contains the **exception class name, message, full stack trace,
      and the recursive `causedBy` chain**; `404` and `200` responses carry no
      `detail`.
    * **GraphQL / Web Components** — Spring GraphQL's default error handling
      returns the exception **message only** (no class name, no stack trace);
      the Web Components viewers render that message.
* Applications can shape this: `ExceptionRecognizer` beans (Wicket, and
  message selection in the RESTfulObjects viewer) and
  `ErrorReportingService` (Wicket) control the user-facing text and the
  stack-trace policy.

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
  discoverability and is not a vulnerability. The exposure is **not
  configurable**: `WebModuleRestfulObjects` hard-codes the pass-thru paths
  `{base-path}/swagger` and `{base-path}/health` when it registers the
  interaction filter, and no configuration property alters this. _Open
  question for the PMC: whether to make the Swagger endpoint's exposure
  configurable._