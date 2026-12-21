## 1. Reproduce the failures

- [ ] 1.1 Record the source revision, tool versions, reactor membership and clean-cache setup with the viewer still in Causeway.
- [ ] 1.2 Run viewer validation before packaging and trace the Vue Petclinic shared-domain resolution failure.
- [ ] 1.3 Reproduce the HTMX test compilation failure and compare its test classpath with the supported GraphQL mapper API.

## 2. Restore the existing build

- [ ] 2.1 Fix the HTMX Jackson incompatibility and verify that PetClinicHtmxApplication_IntegTest executes its existing assertions.
- [ ] 2.2 Correct Vue validation where needed and check both clean packaging and failure on missing required assets.
- [ ] 2.3 Run the complete viewer reactor and resolve any further GraphQL or sample compatibility defects without weakening coverage.

## 3. Establish the repeatable baseline

- [ ] 3.1 Document reproducible JDK 21, Maven, Node and browser prerequisites and commands, correcting stale viewer build guidance.
- [ ] 3.2 Repeat validation and clean verification in a fresh checkout with isolated dependencies and check every viewer module, Node suite and packaged asset.
- [ ] 3.3 Run HTMX and Vue Playwright acceptance and investigate failures or unexpected skips.
- [ ] 3.4 Confirm default core isolation and rerun the optional reactor selection checks.
- [ ] 3.5 Record the passing revision, commands, module coverage, test totals, skips and asset and browser results for comparison in step 2b.
