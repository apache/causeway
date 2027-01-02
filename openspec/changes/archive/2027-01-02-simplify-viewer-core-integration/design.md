## Context

The separate-dependency-update-streams change insulated viewer PRs from core changes by promoting a tested revision.
Shared releases make early visibility of incompatibilities more useful.

## Goals and non-goals

Remove reverse revision reporting from submodule status and update previews.
Keep the separate Dependabot queues and reviewed core gitlink.

## Decisions

Compare each gitlink with its own upstream branch only.
Viewer CI checks core main independently, so the launcher needs no core remote or viewer metadata.

## Risks and migration

A breaking core change may block unrelated viewer PRs.
Use the logged pair to reproduce failures and coordinate fixes in the combined reactor.
Retire outstanding promotion PRs when deploying the viewer workflow.
Old viewer commits remain usable at existing core pins.
