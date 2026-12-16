# 7. Operational Responsibilities

> **Status: DRAFT** — Apache Causeway Security Model. Part of the [overview](README.md).

The framework implements authentication, authorization, and per-feature
enforcement, but a safe deployment requires the operator to provide the
following. Each item is **not** provided (or not fully provided) by the
framework.

The split of responsibilities is summarized below; the checklists that follow
expand on the *operator* column.

```mermaid
flowchart LR
    subgraph FW[Provided by the framework]
        F1[Authentication SPI + modules]
        F2[Authorization SPI + SecMan default-deny]
        F3[Per-feature server-side enforcement, all viewers]
        F4[BCrypt password storage, generic login errors]
        F5[CSRF + strict CSP in Web Components viewers]
    end
    subgraph APP[Provided by the application]
        A1[Object-level / row security in domain code]
        A2[Upload and content validation]
        A3[Parameterized queries]
        A4[Audit trails where compliance requires]
    end
    subgraph OP[Provided by the operator]
        O1[TLS/HSTS, session cookie flags]
        O2[Brute-force throttling]
        O3[Secrets management]
        O4[Database protection, at-rest encryption]
        O5[Log access control]
        O6[Dependency CVE patching]
    end
    FW ~~~ APP
    APP ~~~ OP
```

## Must-do for production deployments

1. **Never enable development security modules in production.**
   `security/bypass` (no auth, all access) and `security/simple`
   (in-memory users) are for local development and testing only. The
   single-user mode is likewise a development convenience.
2. **Enforce TLS** for all traffic (reverse proxy, Keycloak, or Spring Boot
   SSL configuration) and use the `Secure` flag on session cookies;
   consider HSTS. The framework does not enforce any of this.
3. **Protect against brute-force guessing** at the infrastructure level
   (reverse-proxy/WAF rate limiting, or IdP features such as Keycloak's
   brute-force detection). The framework has no throttling, back-off, or
   automatic lockout; SecMan account locking is manual.
4. **Harden the session configuration** (cookie `HttpOnly`/`Secure`/
   `SameSite`, session timeout, session fixation behavior) via Spring Boot /
   container configuration.
5. **Protect secrets**: keep database credentials, OAuth2 client secrets, and
   any other secrets out of the repository and out of domain data; use
   environment variables, a vault, or equivalent.
6. **Restrict access to logs and audit data** to trusted roles; assume log
   and audit content includes user-supplied data (see
   [6](06-logging-and-information-disclosure.md)).
7. **Protect the database**: network-level access control and, where
   required by your risk assessment, encryption at rest. The framework
   trusts its persistence store (see [5](05-data-at-rest-and-secrets.md)).
8. **Keep dependencies current**: the framework depends on Spring Boot,
   Spring Security, Hibernate and many third-party libraries. Operators
   should track CVEs in the full dependency tree of their application, not
   only in the Causeway framework itself, and apply updates promptly.
9. **Review the public endpoints**: the REST API's `/swagger` and `/health`
   endpoints are public by design. If your threat model does not accept that,
   place the API behind infrastructure that restricts access, or reconfigure
   as supported.
10. **Administer SecMan data carefully**: if using SecMan, change the
    default/seeded administrative account's password immediately, keep the
    set of users with SecMan administrative roles minimal, and use
    least-privilege role assignments. Recall that permission grants are
    per feature, not per object — grant only the features a role needs, and
    implement object-level restrictions in domain code where required
    (see [3](03-authorization.md)).
11. **Do not expose development-only functionality**: fixture installation
    and other prototyping features are intended for development and testing.
    Exposing them (via permissions) in production is an explicit operator
    decision.
12. **Validate user-supplied content in application code**: uploaded
    binary/BLOB content, and any content rendered or re-used by the
    application, must be validated and handled safely by the application.

## Recommended (defense in depth)

* Deploy behind a WAF / reverse proxy with request rate limiting.
* Use Keycloak (or equivalent) for authentication to obtain enterprise SSO,
  MFA, and account-protection features.
* Enable the audit/execution log extensions if your compliance requirements
  demand traceability of data modifications.
* Monitor and alert on authentication failures and on privilege changes to
  SecMan users/roles/permissions.