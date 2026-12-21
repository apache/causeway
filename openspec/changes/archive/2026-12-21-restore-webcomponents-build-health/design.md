## Context

The default core build excludes the viewer.
Step 1 proved that Maven selects the intended projects but only 70 of 71 selected projects passed test compilation.
PetClinicHtmxApplication_IntegTest imports com.fasterxml.jackson.databind without a matching test dependency.
During a separate validate-only run, the Vue sample could not resolve the shared Petclinic domain JAR before packaging.
Neither observation establishes whether the entire viewer can pass verification today.

## Goals / Non-Goals

Establish a passing, repeatable baseline in the current monorepo with the existing viewer and sample modules.
Keep ordinary core builds independent of viewer prerequisites.
Do not move source files between repositories or change viewer ownership.

## Decisions

### Diagnose before changing dependencies

Compare the effective HTMX test classpath with the mapper API used by the current GraphQL stack.
Prefer the supported mapper where compatible and retain the existing assertions about JSON and behaviour.
If a legacy dependency is necessary, justify its test scope.
Exercise the affected test directly and confirm it actually ran.

Reproduce Vue validation before installing any viewer projects.
Inspect the validate-phase asset check and its dependency resolution requirements.
If it needs a packaged sibling unnecessarily, separate asset validation from dependency resolution while retaining a negative check for missing assets.
Run a clean packaging lifecycle separately to detect phase-ordering defects.

### Capture a baseline that survives the move

Use JDK 21 and record the exact Maven, Node, npm and browser versions.
Use a clean checkout without a local marker and an isolated Maven repository with no preinstalled Causeway artifacts.
Run root `mvn -Pviewer-webcomponents validate` before packaging, then `mvn -Pviewer-webcomponents clean verify` with the same isolated repository.
Document any required bootstrap commands and ensure they cannot supply a stale viewer artifact.
Verify the viewer aggregator, six library modules and four embedded sample modules, including the shared domain.
Check Node tests, packaged assets and GraphQL interactions.
Run the existing HTMX and Vue browser suites separately using their documented Playwright profiles and headless Chromium.
Keep browser prerequisites opt-in for normal contributors.

Record the tested implementation SHA, environment, commands, module list, test totals, skips, asset checks and browser results.
Store portable evidence without machine-specific paths or raw build logs.
After the independent merge, step 2b must rerun these checks on its exact starting revision.
Compare equivalent viewer tests and packaged contents across layouts even when Maven entry points differ.

## Risks / Trade-offs

- A warm cache can conceal the Vue failure.
  Repeat validation in a fresh local repository before any viewer installation.
- Green summaries can hide skipped tests.
  Check individual test reports and explain existing exclusions.
- Broader incompatibilities may surface after compilation.
  Resolve them against existing contracts or report the blocker and keep extraction on hold.
- A missing browser or unrelated reactor failure can prevent a complete baseline.
  Record partial evidence and rerun the affected checks before declaring readiness.
