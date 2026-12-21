## Context

The root POM activates the released profile unless skip.essential is set.
The module-all property adds Antora and regression tests.
The viewer module is commented out after a GraphQL upgrade, but its sources still live under viewers/webcomponents.
The Vue specification already governs behaviour when those modules are built.
This change governs whether Maven selects them.

## Goals / Non-Goals

Make source availability independent of build selection while keeping core builds unchanged.
Give developers a persistent local choice and CI an explicit command.
Leave physical extraction, dependency update policies, application orchestration and mandatory release checks to later roadmap items.

## Decisions

### Keep paths stable across extraction

Document these as planned direct children of apache/causeway.
Use public HTTPS URLs so readers can initialise a checkout without write credentials.

| Worktree path | Clone URL |
|---|---|
| viewers/webcomponents | https://github.com/apache/causeway-viewer-webcomponents.git |
| apps/helloworld | https://github.com/apache/causeway-app-helloworld.git |
| apps/simpleapp | https://github.com/apache/causeway-app-simpleapp.git |
| apps/petclinic | https://github.com/apache/causeway-app-petclinic.git |
| apps/referenceapp | https://github.com/apache/causeway-app-referenceapp.git |

Introduce actual .gitmodules entries and gitlinks together in the corresponding migrations.
Until then the viewer uses the existing tracked source tree.
After migration, initialise a selected path with `git submodule update --init -- <path>` and verify its recorded revision.
Start development on a branch in the child repository and publish the reviewed child commit before proposing the parent pin update.
Never follow a moving branch implicitly during the build.

### Declare the viewer once

Replace the commented declaration with one root profile named `viewer-webcomponents` that lists `viewers/webcomponents`.
Activate it by the existence of the root-relative file `.build/viewer-webcomponents` or explicitly with `-Pviewer-webcomponents`.
Use a single profile so simultaneous activation cannot duplicate projects.
Checking for the viewer POM itself would make a populated clone opt in unintentionally.
Ignore the local marker and document how to remove it.
Reserve `.build/app-helloworld`, `.build/app-simpleapp`, `.build/app-petclinic` and `.build/app-referenceapp` for step 8.
No app marker selects Maven modules in this change.

Leave released, skip.essential, module-all and existing release profile semantics intact.
CI should use a clean worktree and select the viewer explicitly when needed.
Do not add file-existence guards that silently omit a requested missing viewer.
Maven resolves child POMs before lifecycle plugins run, so use its missing-module diagnostic and document recovery by path.
Before extraction restore the tracked sources, and after extraction initialise the pinned checkout.

## Risks / Trade-offs

- A working reactor selection does not establish that the viewer compiles against current GraphQL.
  Test membership independently of compilation and record any separate compatibility failures for step 2.
- An ignored marker can affect subsequent builds in the same worktree.
  Test removal and use isolated checkouts for absent-source scenarios.
- The archived ReferenceApp regression suite rejected live external inputs for reproducibility.
  Keep existing fixtures intact and require pinned sources when migrations occur.
