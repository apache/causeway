## Why

[Workspace run 53005841943](https://github.com/apache/causeway-workspace/actions/runs/53005841943) passed all four jobs for workspace pins and core main.
[CAUSEWAY-4087](https://issues.apache.org/jira/browse/CAUSEWAY-4087) step 3h can now retire the duplicate core launcher and experimental workflow.

## What Changes

- **BREAKING** Remove the core build.sh commands, image lock, launcher tests and experimental container workflow.
- Document native development and snapshot consumption in core and point release verification at apache/causeway-workspace.
- Correct the separate image README's references to core.

## Capabilities

### Modified Capabilities

- `local-development-builds` uses host Maven for development and downstream snapshots.
- `containerised-build-verification` delegates isolated committed builds to the workspace.
- `image-build-commands` retains the core reactor and viewer evidence contract.
- `parallel-container-ci` moves comparison runs out of core.

## Impact

Core keeps its Maven configuration, optional viewer pin, suite list, primary CI and supporting scripts.
The workspace already implements verification and replay.
No new image or release credentials are required.
