# Establish a dedicated release workspace

[Coordinated release roadmap](../README.md) · Step 3g · CAUSEWAY-4087

The [archived proposal](https://github.com/apache/causeway-workspace/blob/main/openspec/changes/archive/2026-12-31-establish-release-workspace/proposal.md) lives in apache/causeway-workspace.
The workspace owns host Git operations, recursive source pins, the image lock, ignored publishing destinations and a non-building IntelliJ POM.
Publishing clones are included unless the operator selects `--no-publishing`.
Updates preview by default and leave pin commits to the release manager.

Reuse the [3f image interface](../../../changes/archive/2026-12-31-move-build-logic-into-image/proposal.md) in [3h](../../../changes/archive/2026-12-31-retire-core-build-launcher/proposal.md).
No image, core launcher or CI change is needed for 3g.
