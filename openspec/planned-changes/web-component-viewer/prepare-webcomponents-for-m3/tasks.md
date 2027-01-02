## 1. Manage and verify viewer dependencies

- [ ] 1.1 Add the Vue viewer and both host-specific SecMan integrations to the Causeway BOM alongside foundation and HTMX.
- [ ] 1.2 Add a viewer-enabled check comparing the pinned deployable modules with managed coordinates, preserving the aggregator and excluding samples.
- [ ] 1.3 Verify core-only BOM processing and the optional combined build with explicit HTMX activation.
- [ ] 1.4 Create an isolated external BOM consumer and test all five versionless viewer dependencies and check that both SecMan integrations resolve the framework extension transitively, including failure on a missing or mismatched artifact.

## 2. Make both installations reproducible

- [ ] 2.1 Check candidate assembly in causeway-workspace for all five viewer JARs, POMs and parent resolution and correct any omissions.
- [ ] 2.2 In the viewer repository, document and exercise versioning, building, packing and installing the Vue package with its peers from matching release sources.
- [ ] 2.3 Update both getting-started guides with clean application setup, rich GraphQL prerequisites, server resources, explicit activation and separate source sample instructions.
- [ ] 2.4 Rehearse both guides in independent applications using isolated staged artifacts and exercise object rendering and action invocation in a browser.

## 3. Integrate framework documentation

- [ ] 3.1 Link the overview conditionally from the documentation home and Components landing page and remove the fixed viewer count.
- [ ] 3.2 Update deployment options and Maven dependencies guidance to cover host selection, dependencies and Wicket limitations.
- [ ] 3.3 Add CAUSEWAY-4056 to the M3 feature notes with conditional links to the guides.
- [ ] 3.4 Check the configuration tables against the pinned sources, distinguish Vue options and link the configuration index to HTMX and both SecMan integrations.
- [ ] 3.5 Inventory public viewer Java types, integrate their API pages and verify the viewer index after regeneration.

## 4. Update the global menu and validate the site

- [ ] 4.1 In causeway-antora, add a conditional Web Component Viewers entry beside Wicket in src/partials/header-content.hbs using the site root and component availability.
- [ ] 4.2 Test header rendering with and without viewer content and rebuild build/ui-bundle.zip.
- [ ] 4.3 Repeat the menu checks using the remote UI bundle selected by both unmodified playbooks and record its identity.
- [ ] 4.4 Run scripts/ci/check-viewer-docs.sh and build both site and verification playbooks with and without the viewer.
- [ ] 4.5 Test rendered menus from home and nested pages, follow both host guides and reference links, and check for broken links and regressions in existing viewer entries.

## 5. Verify the M3 candidate

- [ ] 5.1 Repeat dependency resolution and both browser walkthroughs with fresh caches against the actual candidate and check for snapshot leakage.
- [ ] 5.2 Record candidate coordinates, Vue package provenance, framework and viewer revisions, UI bundle identity, site checks and consumer results separately from rehearsal evidence.
