# Investigate an optional sandbox for coding agents

[Coordinated release roadmap](../README.md) · Parallel investigation · Causeway and causeway-build-image

## Why

A coding agent needs to edit and test working files, run tools and prepare reviewable commits in isolation.
Developers should retain their usual host checkouts, IntelliJ setup and Maven workflow.
The sandbox should work independently of the release workspace and its credentials.

## Questions to investigate

- Can Docker Sandboxes support a normal clone, a linked worktree and the optional viewer submodule?
  Compare sharing a selected checkout with using a disposable clone and returning a patch or branch.
  Check which host files and Git metadata the agent can read or change.
- Can the sandbox reuse the published Causeway build image directly?
  Compare that with extracting a common toolchain stage for separate build and agent images, or maintaining a separate sandbox image.
  Assess JDK, Maven, Node, Git, OpenSpec, agent tooling and browser test needs, along with update ownership and rebuild costs.
- How should dependency downloads, per-sandbox caches, network access and Git permissions work?
  Keep release credentials, the host Docker socket and unrelated host repositories outside the sandbox.
  Identify which actions require explicit developer approval.

## Evidence for a decision

Try a small core edit and a viewer edit, run targeted Maven tests on the edited files and exercise a browser acceptance test.
Show how a developer inspects the diff, keeps an approved change and discards an unwanted run without losing existing edits.
Check isolation with harmless sentinel files and confirm that a fresh sandbox can reproduce the tests.
Record setup effort, limitations and a recommendation on image reuse before proposing implementation.
No sandbox decision is required for release automation.
