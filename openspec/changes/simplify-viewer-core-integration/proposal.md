## Why

Causeway and its viewer ship together but manage dependency updates separately.
Maintaining a second revision in the viewer creates recurring integration work.

## What Changes

Remove reverse revision reporting from submodule status and update previews.

## Capabilities

### Modified Capabilities

- dependency-update-ownership – Remove the core baseline row and core fetch from the launcher.

## Impact

Compare each gitlink with its own upstream branch only.
Viewer CI checks core main independently, so the launcher needs no core remote or viewer metadata.
