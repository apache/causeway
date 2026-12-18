# 5. Data at Rest and Secrets

> **Status: DRAFT** — Apache Causeway Security Model. Part of the [overview](README.md).

## Guarantee: none for general data — the database is trusted

* The framework provides **no encryption at rest and no field-level
  encryption** for application data. Data is written to and read from the
  configured persistence store as-is (see trust assumption A2,
  [1](01-trust-boundaries-and-actors.md)).
* Protecting data at rest (database encryption, disk encryption, access
  control on the database itself) is an **operator responsibility**.
* The framework does not make security-relevant decisions based on the
  integrity of persisted data; it assumes the database is trustworthy.

```mermaid
flowchart TD
    subgraph IN[What flows into the application]
        PW[SecMan user passwords]
        DATA[Domain data, incl. user uploads]
        SEC[Secrets: DB credentials, OAuth2 keys]
    end
    PW -->|BCrypt one-way hash| H[("Database: password hashes only")]
    DATA -->|unencrypted, as supplied| DB[("Database: plain data")]
    SEC -->|operator-managed: environment, vault| CFG[Spring configuration / environment]
    CFG --> RT[Application runtime]
```

## Guarantee: SecMan passwords are stored hashed only

* SecMan local authentication stores passwords as **one-way password-stretched
  hashes** (BCrypt, via the `encryption-jbcrypt` or `encryption-spring`
  implementation). Clear-text passwords are not persisted by SecMan.
* Users with a `null`/blank password cannot authenticate locally.

## Secrets management

* **The framework does not manage secrets.** Application secrets (database
  credentials, OAuth2 client secrets, API keys, signing keys) belong in the
  application's Spring configuration / environment, and their protection is
  the operator's responsibility (environment variables, a vault, Spring Cloud
  Config encryption, etc.).
* Operators should not place secrets in domain entities or other application
  data, which would be visible to any user with access to those features.

## Persistence layer and injection

* Application data is persisted through JPA/Hibernate via repositories. The
  framework's own persistence usage parameterizes queries.
* **Application code that writes native SQL with string concatenation or uses
  unparameterized JPQL is the application's own injection risk**; the
  framework does not sanitize query strings built by domain code.
* File/BLOB content uploaded by users through binary properties is stored as
  supplied. **Validation of uploaded content is the application's
  responsibility** (the framework imposes no content-type allow-list).