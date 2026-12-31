# Establish a dedicated release workspace

[Coordinated release roadmap](../README.md) · Step 3g · CAUSEWAY-4087

The active proposal belongs to [apache/causeway-workspace](https://github.com/apache/causeway-workspace) at `openspec/changes/establish-release-workspace/` on `CAUSEWAY-4087-establish-release-workspace`.
The workspace owns host Git operations, recursive source pins, the image lock, ignored publishing destinations and a non-building IntelliJ POM.
Publishing clones are included unless the operator selects `--no-publishing`.
Updates preview by default and leave pin commits to the release manager.

Reuse the [3f image interface](../../../changes/archive/2026-12-31-move-build-logic-into-image/proposal.md) in [3h](../retire-core-build-launcher/proposal.md).
No image, core launcher or CI change is needed for 3g.
