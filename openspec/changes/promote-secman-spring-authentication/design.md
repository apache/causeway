## Context

The [original draft](https://github.com/apache/causeway-viewer-webcomponents/blob/c081e904/openspec/planned-changes/web-component-viewer/promote-htmx-secman-spring-security-bridge/proposal.md) assumed an HTMX-only implementation.
At viewer revision `c081e904` both hosts import `CausewayModuleViewerWebcomponentsSecuritySecman` and qualify the provider as `webcomponentsSecmanAuthenticationProvider`.
The [existing bridge contract](https://github.com/apache/causeway-viewer-webcomponents/blob/c081e904/openspec/specs/web-component-secman-spring-authentication-bridge/spec.md) already separates authentication from browser policy.

## Goals / Non-Goals

Support a Spring application without a viewer and preserve both secured Petclinic experiences.
Leave persistence, password encoding, HTTP policy and authorization with their existing owners.
Exclude OAuth, delegated identity changes and changes to viewer packaging beyond removing the shared bridge.

## Decisions

### Make local authentication a separate SecMan extension

Place the module in `extensions/security/secman/authentication-spring` with `CausewayModuleExtSecmanAuthenticationSpring` in `org.apache.causeway.extensions.secman.authentication.spring`.
Follow the sibling encryption module conventions for parentage, packaging and documentation.
Adding this functionality directly to security-spring would couple all Spring users to SecMan.
Adding it to secman-integration would expose local authentication beans to applications with different authentication mechanisms.
Use explicit module import and verify that ordinary scanning and BOM consumption leave existing security unchanged.

### Keep one authentication path

Reuse the SecMan-qualified password encoder, Spring DAO provider and bounded anonymous interaction for repository access.
Copy the needed profile while the interaction is open and convert the authenticated principal with the existing converter precedence.
Check the generic Spring converter and SecMan user refinement together to prevent duplicate lookups or loss of roles and locales.
Use a shared public qualifier constant for the extension provider so both hosts select the intended bean alongside custom providers.
The provider distinguishes a locked account internally and each host maps all four rejected login cases to the same public response.
Keep HTTP failure presentation, request restoration, security chains, session migration, CSRF and logout with each host.
Document the old and new imports and qualifiers without shipping a duplicate provider.

### Change the two repositories in dependency order

First make the extension available in a framework revision compatible with the old viewer pin.
Use that revision for the viewer standalone build via `.github/framework-revision`.
Replace both dependencies and imports together, remove the old module and transfer its specification ownership, retaining historical links.
Select the resulting reachable viewer revision in Causeway together with the corresponding `scripts/ci/viewer-tests.list` change.
This sequence avoids circular revision dependencies and keeps the old viewer usable during the transition.

## Risks / Trade-offs

- A stale Maven cache can hide the removed artifact → use isolated repositories for standalone and integrated verification.
- The principal class changes package → document reauthentication for deployments retaining serialized sessions across upgrades.
- Test counts can fall silently → check moved tests in the core reports and both secured applications in integration and Chromium reports.

## Migration Plan

Direct snapshot consumers replace the artifact and configuration class and update explicit bean references.
Users importing the two host modules keep their current imports.
Roll back the viewer pin and test inventory together if a host regresses.
The unused extension can remain in the framework while consumers revert.
