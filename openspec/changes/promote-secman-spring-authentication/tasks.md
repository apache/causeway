## 1. Add the framework extension

- [x] 1.1 Register authentication-spring under extensions/security/secman and manage its artifact in the Causeway BOM.
- [x] 1.2 Port the shared user lookup, principal, converter and Spring provider configuration into the SecMan namespace with explicit import and a stable provider qualifier.
- [x] 1.3 Migrate the bridge tests and cover valid, incorrect, absent, locked and passwordless accounts plus interaction and repository failures.
- [x] 1.4 Verify role, tenancy and locale conversion, credential erasure and serialization with Spring and SecMan refinement active.
- [x] 1.5 Test a viewer-free consumer using the BOM and verify that omitting the import preserves existing authentication beans and behaviour.
- [x] 1.6 Verify the core build without the optional viewer and confirm the old viewer pin still builds against the extended framework.

## 2. Migrate the viewer consumers

- [x] 2.1 Select a compatible framework revision for standalone viewer CI and replace the two host dependencies, module imports and provider qualifiers.
- [x] 2.2 Remove the shared viewer module and its reactor entry and adjust viewer test inventories and library counts.
- [x] 2.3 Retain the viewer-specific contracts and point the viewer ownership index and superseded bridge draft to the framework capability.
- [ ] 2.4 Run standalone verification against clean framework artifacts and check that neither host resolves the old bridge.
- [x] 2.5 Select the verified viewer revision in Causeway and adjust scripts/ci/viewer-tests.list and related reactor checks to reflect test ownership.

## 3. Document and verify integration

- [x] 3.1 Add SecMan guide and navigation entries with Maven coordinates, imports, persistence and encoder prerequisites and an example without a viewer.
- [x] 3.2 Update both viewer guides and migration instructions for direct consumers, including qualifier changes, custom providers and session compatibility.
- [x] 3.3 Build the integrated documentation and verify links between the extension and host guides.
- [ ] 3.4 Verify the combined reactor with the viewer profile and an isolated repository and confirm the framework and host test reports include all expected suites.
- [ ] 3.5 Run secured HTMX and Vue Petclinic integration and Chromium suites and check login failures, protected routes, session migration, CSRF, GraphQL identity and logout.
