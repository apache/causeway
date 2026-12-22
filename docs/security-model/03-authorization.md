# 3. Authorization

> **Status: DRAFT** — Apache Causeway Security Model. Part of the [overview](README.md).

## Guarantee: per-feature, server-side enforcement

Once a user is authenticated, every access to a domain feature (entity type,
action, property, collection, domain service, or its member) is checked
server-side against the active `Authorizor` **at interaction time** — for the
web UI, the RESTful API, and every viewer, not only in the UI layer. A
feature the user may not use is hidden in the UI *and* rejected if invoked
directly (e.g. by crafting a request or URL).

The `Authorizor` SPI has two checks:

* `isVisible` — may the user *see* the feature (maps to SecMan's `VIEWING`
  permission mode)?
* `isUsable` — may the user *invoke/modify* through the feature (maps to
  SecMan's `CHANGING` permission mode)?

Enforcement is layered. In addition to the interaction-time checks above, the
metamodel exposes permission-gated capability handles
(`AssociationHandle`): reading a property or collection, or writing a
property, through the safe handle re-checks the same visibility/usability
consent at member-access time and reports a `Veto` if it fails. The RESTful
API's update path and the GraphQL viewer's member access go through these
gated handles, so the "hidden and rejected" property holds even when a caller
addresses a member directly on a managed object.

## Guarantee: SecMan is default-deny

The reference authorizer, **SecMan** (`AuthorizorSecman`), **denies by
default**: if the current user has no permission record granting the feature,
access is denied. The only feature always visible and usable to any
authenticated user is `logout`. An authenticated user with no granted
permissions can therefore see effectively nothing.

```mermaid
flowchart LR
    REQ[Authenticated request: view or change feature F]
    LG{Is F the logout action?}
    LD[Load user permission set - per-interaction cache]
    MG{A permission grants the required mode<br/>VIEWING or CHANGING on F?}
    OK[Granted]
    NO[Denied - default-deny]
    UI[Enforced identically on every viewer, incl. REST API]
    REQ --> LG
    LG -->|yes| OK
    LG -->|no| LD
    LD --> MG
    MG -->|yes| OK
    MG -->|no, incl. no permission set at all| NO
    OK --> UI
```

## Guarantee: authorization granularity is per feature, not per object

Permissions are granted over **features of the metamodel** (an entity type, a
specific action, property or collection, a domain service or method) — not
over individual object instances. Consequences operators must understand:

* If a user may view the `Order` entity type, they may view **all** `Order`
  instances. The framework does not implement row-level / object-level
  security.
* **Applications that need object-level restrictions (e.g. "each clerk may
  only see their own customers") must implement them in domain code**
  (e.g. via the `UserService` and domain logic, or via SecMan tenancy
  records where appropriate). The framework does not guarantee
  instance-level isolation.

## Roles and permissions are domain data (SecMan)

With SecMan, users, roles, permissions, and (optionally) tenancy records are
themselves domain entities stored in the application database and administered
through the application UI (or its REST API) by users who have been granted
the corresponding SecMan features. This is by design: it means

* an application administrator who can create users and assign permissions
  can grant themselves (or anyone) access to any feature — **an admin account
  is trusted with full control of the application**, including effectively
  arbitrary code execution through powerful actions (see
  [8](08-expected-behaviors-not-vulnerabilities.md));
* the SecMan entities are protected by the same default-deny mechanism: a
  user cannot administer users/roles/permissions unless explicitly granted
  the SecMan features for doing so.

## Development authorizers

* `AuthorizorBypass` grants everything to everyone. **Development and testing
  only — must not be enabled in production.**
* `SimpleAuthorizor` evaluates an in-memory realm. **Development and testing
  only.**

## Note: `AssociationHandle.Unsafe` (ungated escape hatch)

The `AssociationHandle` API also exposes a public `Unsafe` variant whose
`get`/`set` methods **ignore the visibility, usability, and validity
checks**. It is intended for framework-internal use — serialization,
snapshots, sorting, representation rendering, and code that runs inside an
already-authorized interaction or in a framework (`PASS_THROUGH`) context.
Application code **must not** use it to read or write member values: doing
so bypasses the member-level re-check, although it does *not* bypass
authentication, nor the authorization of the interaction itself.

## Anonymous access

Apps may be configured to serve anonymous users (e.g. public catalog
scenarios) by granting permissions to the anonymous principal. This is an
explicit application decision; with SecMan's default-deny behavior, anonymous
users get no access to anything that has not been explicitly granted.

## Auditing (supporting control, not a guarantee)

Causeway provides auditing mechanisms (interaction tracking,
`EntityPropertyChangeSubscriber` / `CommandSubscriber` SPIs, Execution Log,
Command Log and Audit Trail extensions) that let applications record *who did
what to which data*. These are optional and application-decided; the
framework does not guarantee that any audit trail exists.