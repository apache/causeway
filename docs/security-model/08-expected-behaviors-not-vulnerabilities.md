# 8. Expected Behaviors — Not Vulnerabilities

> **Status: DRAFT** — Apache Causeway Security Model. Part of the [overview](README.md).
>
> For security researchers: the behaviors below are **by design**. Reports
> describing only these behaviors are not vulnerabilities. Reports that
> *extend* these behaviors (e.g. an unauthenticated user reaching data
> behind a permission that was never granted, or a feature visible to a user
> whose SecMan permissions deny it) **are** vulnerabilities and are
> welcome.

The triage flow below summarizes how a report should be assessed.

```mermaid
flowchart LR
    S[Reported behavior] --> Q1{Reaches data or functionality the user was<br/>never granted permission for?}
    Q1 -->|yes| V[Likely a vulnerability - report via project process]
    Q1 -->|no| Q2{Unauthenticated request reaching<br/>authentication-protected data?}
    Q2 -->|yes| V
    Q2 -->|no| Q3{Listed as expected behavior below?<br/>version, swagger, metamodel, all instances,<br/>admin power, dev modules, fixtures}
    Q3 -->|yes| E[Expected by design - not a vulnerability]
    Q3 -->|no| T[PMC triage: may be addressed as hardening]
```

## Q&A

**Q. Users with admin authorization on the web interface can trigger
arbitrary business logic (send e-mail, print documents, run shell commands
via actions). Is that a problem?**
A. No — it is by design. Domain actions are the application's business logic;
"there are no limitations on what an action can do". Any user who has been
granted a powerful action holds whatever capability that action implements,
up to full code execution in the app's JVM. Granting such permissions is
therefore an act of trust, and SecMan administrative accounts are treated as
fully trusted (see
[3](03-authorization.md)).

**Q. An unauthenticated user can determine the deployed Apache Causeway
version.**
A. Not a vulnerability. The framework is branded in the UI, and API metadata
endpoints exist for discoverability. Operators must not rely on version
obscuring.

**Q. An attacker can discover which usernames exist.**
A. Not via the login flow: authentication failures use a generic "Invalid
username or password" message regardless of whether the user exists
(`SecmanUserDetailsService`). Usernames are visible in the application UI to
users who have been granted the SecMan features to view them — which is
expected behavior for those (typically administrative) roles.

**Q. The framework does not protect against brute-force password guessing.**
A. Expected. Brute-force protection is an operator/infrastructure
responsibility (see [2](02-authentication.md) and
[7](07-operational-responsibilities.md)).

**Q. Logs / audit trails may contain credentials or sensitive data.**
A. The framework does not log credentials, but logs and audit records may
contain user-supplied domain data. Log content is *not* guaranteed safe for
exposure to users with read-only authorization; access to logs is an
operator responsibility (see [6](06-logging-and-information-disclosure.md)).

**Q. The REST API's Swagger endpoint (and, to authenticated users, the
metamodel) reveals the application's domain model structure.**
A. Expected. The UI is generated from the metamodel at runtime; exposing it
to the users who may use the app is essential. The public Swagger endpoint
is a deliberate discoverability trade-off; see
[6](06-logging-and-information-disclosure.md).

**Q. A user with permission to view an entity type can view *all* instances
of it (by guessing/predicting object ids).**
A. Expected. Authorization is per feature, not per object; the framework does
not provide row-level security (see [3](03-authorization.md)).

**Q. The `/health` endpoint is public.**
A. Expected; it exists for load balancers and orchestration health checks.

**Q. Fixture installation can (re)write application data.**
A. Expected as a development/testing feature. It should not be exposed in
production; if an operator grants it to production users, that is an explicit
operator decision, not a framework defect.

**Q. The Bypass or Simple security modules allow anyone in / anyone out.**
A. Expected — they are explicitly development/testing modules and must not
be enabled in production (see [7](07-operational-responsibilities.md)).

## Areas we do not guarantee but strive for

In places where this document states **Guarantee: none** (row-level
security, brute-force protection, log scrubbing, at-rest encryption,
transport enforcement), we do not promise the property, but we *do* strive
for it where practical and we **welcome reports** about shortcomings in these
areas; they may be addressed as security hardening improvements rather than
as defects.