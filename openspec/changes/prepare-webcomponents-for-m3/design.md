## Context

After CAUSEWAY-4096 the viewer provides twelve Antora pages and five library JARs.
Causeway already includes the guide in both active playbooks and in conditional sidebar navigation.
The separate [header template](https://github.com/apache/causeway-antora/blob/master/src/partials/header-content.hbs) lists Wicket, GraphQL and REST explicitly.
The active playbooks `antora/playbooks/site.yml` and `antora/playbooks/site-verify.yml` fetch [build/ui-bundle.zip](https://github.com/apache/causeway-antora/blob/master/build/ui-bundle.zip?raw=true) from the `master` branch of `apache/causeway-antora` with `snapshot: true`.
The local bundle path is commented out in both playbooks.

## Goals / Non-Goals

Make a released application reproducible from the published instructions and expose those instructions from the framework site.
Retain optional checkout, explicit HTMX activation and independent ownership of the guides.
Exclude new runtime features, a component catalogue and changes to unrelated release infrastructure.

## Decisions

### Verify from outside the reactor

Retain the aggregator POM and existing foundation and HTMX entries in `bom/pom.xml`.
Use the same group and project version for the Vue viewer and both host-specific SecMan integrations.
Both integrations depend on the separately managed framework extension `org.apache.causeway.extensions:causeway-extensions-secman-authentication-spring`.
Compare managed coordinates with the pinned library POMs during viewer verification, excluding the four non-deployed samples.
A reactor build alone can mask missing published parents, POMs and transitive dependencies.
Use an isolated staging repository for rehearsal and repeat against the M3 candidate with empty caches and no reactor resolution.
Exercise both guide paths in small external applications with a rich GraphQL backend.

### Give Vue users a reproducible package source

Use a versioned npm tarball built from the matching viewer release sources as the baseline installation path.
Document the source revision, build and pack commands, Vue and Router peers, and backend assets.
Verify package metadata and contents independently of Maven version substitution.
A registry command is convenient but requires evidence that the matching package is available.
This proposal does not authorise publication.

### Link each viewer and the shared security extension

Place Web UI (HTMX) and Web UI (Vue) beside Wicket under Components → Viewers.
Link through `siteRootPath` to each getting-started guide and retain the shared overview on the framework pages.
Link SecMan Spring Authentication under Extensions → Security even when both viewers are absent.
Use the presence of the webcomponents component in the Antora site model to guard the header across all pages.
Use the existing `with-webcomponents` guard for optional AsciiDoc cross-references.
Use a temporary playbook override to preview the locally rebuilt bundle.
Repeat the navigation checks with the unmodified playbooks after the updated remote bundle is available.

### Keep references close to their source

Link the configuration index to the viewer-owned settings and SecMan tables and document Vue frontend options separately.
Check names and defaults against source.
Include public viewer bootstrap and extension types in the API reference through the existing generation pipeline where supported.
Use maintained linked pages for types outside generator coverage.
Avoid editing generated output alone or indexing internal classes.
Document routing, deployment and supported limitations using the existing Petclinic walkthroughs.

## Risks / Trade-offs

- A cached bundle can hide a stale header → record bundle identity and test rendered links on root and nested pages.
- Independent repository changes can drift → record framework, viewer and UI revisions with candidate evidence and repeat after pin changes.
- Candidate artifacts may be unavailable during development → identify rehearsal results separately and leave candidate checks outstanding until exercised.

## Migration Plan

Prepare viewer guide and UI updates in their owning repositories, then select compatible revisions for framework and workspace verification.
Run integrated and core-only site checks before promoting the candidate.
If verification fails, retain the last working pins and bundle, correct the affected repository and repeat the checks.
