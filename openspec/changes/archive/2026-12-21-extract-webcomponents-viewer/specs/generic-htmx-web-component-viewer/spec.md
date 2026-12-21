## REMOVED Requirements

### Requirement: Full-project reactor integration

**Reason**: The ordinary core reactor excludes the optional viewer under CAUSEWAY-4087.
The previous HTMX requirement conflicts with the framework's optional-submodule-builds specification.

**Migration**: Use the viewer-webcomponents Maven profile or its worktree marker for combined builds.
The webcomponents-repository-integration specification retains application-level opt-in and governs the pinned reactor.
