## 1. Establish compatible starter inputs

- [ ] 1.1 Record core and app branch heads, defaults, release candidates and current branch consumers in documentation and scripts.
- [ ] 1.2 Confirm independent default and v4 clone results for each app with fresh caches, documented commands and Wicket login.
- [ ] 1.3 Verify the selected v4-SNAPSHOT commits are public and reproduce both standalone builds against the recorded locally installed Causeway snapshot.

## 2. Integrate the reviewed revisions

- [ ] 2.1 Register both HTTPS submodules in the workspace under `repos/` and pin the verified development commits without changing the viewer gitlink.
- [ ] 2.2 Document selective initialisation, pin comparison, development, updates and rollback and distinguish the nested viewer from the two workspace starters and the remaining planned apps.
- [ ] 2.3 Update branch references in starter and release guides and adapt release verification lookups where necessary, preserving previous candidate access.

## 3. Verify checkout and build independence

- [ ] 3.1 Test clean workspace clones with neither starter, each separately and both together, including comparison of checked-out SHAs with the recorded gitlinks.
- [ ] 3.2 Compare default, module-all and viewer-enabled reactor membership across those layouts and confirm no automatic app checkout or aggregation.
- [ ] 3.3 Install the framework in an isolated cache and run both pinned app builds and logins separately, recording effective parents, versions and all tested SHAs.
- [ ] 3.4 Rehearse release candidate lookup and verification with the documented settings and confirm rollback to the previous pin or checkout layout.
