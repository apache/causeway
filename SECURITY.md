# Apache Causeway Security Policy

## Reporting a security vulnerability

Security issues must be reported **privately** to the ASF Security Team:

* **Email: `security@apache.org`** — with **"Causeway"** in the subject line.
* Follow the [Apache Software Foundation's security reporting
  guidelines](https://www.apache.org/security/) (one plain-text email per
  vulnerability; unencrypted).
* **Do not** report security vulnerabilities via public GitHub issues.

Known vulnerabilities and advisories are listed on the project's page in the
[ASF project security listing](https://security.apache.org/projects/causeway/).

## Security model

The assumptions and guarantees Apache Causeway makes with respect to security —
intended for operators deploying Causeway-based apps and for security
researchers triaging potential issues — are documented in
[`docs/security-model/`](docs/security-model/README.md). It covers trust
boundaries, authentication, authorization, transport and sessions, data at
rest and secrets, logging and information disclosure, operational
responsibilities, and expected behaviors that are **not** vulnerabilities.