# Deliberate integration

Use Bash and Git from the Causeway root.
These checks exercise the change to report only direct submodule revisions.

## MT-1 Refresh status

**Given** an initialised viewer at the recorded pin and network access to its upstream.

**When** running `./submodules.sh status` followed by `./submodules.sh status --fetch`.

**Then** compare Expected and Actual with `git submodule status`.
Only the viewer upstream tip is refreshed and the report contains no core baseline.
The gitlink remains unchanged.

Result:

## MT-2 Reviewed updates

**Given** Git with local file transport available for disposable fixtures.

**When** running `bash scripts/ci/check-submodules.sh`.

**Then** expect “Submodule checks passed” even with the simulated core remote unavailable.
The fixture checks preview, explicit staging and rejection of changed selections, and cleans up automatically.

Result:

## MT-3 Viewer verification

**Given** the companion viewer change deployed to its repository and a viewer PR.

**When** inspecting its verification log.

**Then** confirm a single core main checkout, both source revisions and no revision promotion.
Confirm the Causeway gitlink remains unchanged until a separate reviewed update.
Hosted execution remains unverified.

Result:
