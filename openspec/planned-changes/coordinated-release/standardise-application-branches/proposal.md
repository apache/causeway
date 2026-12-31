# Standardise application branches and release names

[Coordinated release roadmap](../README.md) · Follow-up to [agent skills step 4b](../../../completed-roadmaps/agent-skills/roll-out-shared-skills/proposal.md#4b-applications)

## Why

Contributors should be able to clone any of the four applications for current development and check out a specific framework release by version.
With JPA as the only supported persistence option for v4, new branch and release names no longer need a persistence suffix.

## Proposed changes

Prefer `main` as the default development branch for all four applications.

| Application | Transition |
|---|---|
| HelloWorld | Move development from `v4-jpa-SNAPSHOT` to `main` and change the GitHub default from `v3-jpa`. |
| SimpleApp | Move development from `v4-jpa-SNAPSHOT` to `main` and change the GitHub default from `v3-jpa`. |
| Petclinic | Keep `main` as the development branch through the v4 migration. |
| ReferenceApp | Rename `master` to `main` and update the GitHub default. |

Choose a common convention for all four applications, either a tag or a branch per release, named by version such as `4.0.0-M3`.
Record the release commit before returning the development branch to the next snapshot.
Update clone instructions, CI, branch protection, release tooling and automated skill update targets as each repository switches.
Leave legacy branches and historical tags intact during this change.

## Acceptance

For each application, verify that a fresh clone selects the development branch and that checking out the release name reproduces the released sources after development resumes.
