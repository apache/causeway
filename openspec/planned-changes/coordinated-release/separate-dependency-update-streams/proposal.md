# Separate dependency updates and CI

[Coordinated release roadmap](../README.md) · Step 3 · All six repositories

## Why

Core and viewer maintainers need independent update queues and control over when changes reach the combined build.

## What Changes

- Keep core Maven and GitHub Actions updates scoped to Causeway.
- Configure viewer Maven, npm and Actions coverage, inventorying every manifest and lockfile.
- Give each app its own applicable updates and CI as it joins the workspace.
- Check version updates, security alerts and security PR settings separately, including default branch selection and ASF repository settings.
- Build viewer PRs against an identified compatible framework version and test apps as ordinary consumers.
- Let maintainers group reviewed dependency changes into deliberate pin updates in Causeway.

## Acceptance

Demonstrate that a viewer-only dependency update reaches the viewer queue and that core dependencies remain covered.
Record any GitHub settings that need administrator confirmation.
