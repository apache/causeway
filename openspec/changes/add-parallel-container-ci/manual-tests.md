# Container workflow verification

Use a disposable Causeway clone with Docker, Bash and Mike Farah yq v4.
Use a GitHub account with Actions access for the hosted checks after the workflow reaches the default branch.

## MT-1 — Triggers and independent failures

[Hosted verification](specs/parallel-container-ci/spec.md#requirement-optional-hosted-verification) · [Evidence](specs/parallel-container-ci/spec.md#requirement-comparable-run-evidence)

**Given** the workflow file and its offline regression harness.

**When** running these commands from the repository root.

```bash
docker run --rm -i rhysd/actionlint:latest - < .github/workflows/ci-container-verify.yml
./scripts/local/test-container-workflow.sh
```

**Then** lint succeeds and the harness confirms the trigger list, matrix scopes, read permission and disabled fail-fast.
The actual shell steps run with doubles for Git and the launcher.
Check that a viewer build failure returns 42, a submodule failure returns 17, the viewer error reaches its log and core succeeds without submodule setup.
The harness discards its temporary files.
Verify no changes to the existing workflows or their supporting scripts.

Result:

## MT-2 — Manual and scheduled runs

[Hosted verification](specs/parallel-container-ci/spec.md#requirement-optional-hosted-verification) · [Evidence](specs/parallel-container-ci/spec.md#requirement-comparable-run-evidence)

**Given** the merged workflow on the default branch.

**When** using the Actions UI to dispatch Container verification on that branch and inspecting the next scheduled Tuesday run.

**Then** confirm the two jobs run independently at the event SHA with separate artifact names.
Review both summaries and download the logs before the seven-day expiry.
Confirm only the viewer job initialises the pinned checkout.
Check a normal PR for the absence of these jobs.
Record the two run URLs, events, SHAs, conclusions and comparisons below.

Result:

## MT-3 — Compare like inputs

[Evidence](specs/parallel-container-ci/spec.md#requirement-comparable-run-evidence)

**Given** the SHA for each run from MT-2 and a disposable local checkout.

**When** following the contributor guide to run both local verification commands at that SHA, also locate the existing main Java job for the same SHA.

**Then** compare the local and hosted container image digest, optional viewer revision, tools, reactor summary, test outcomes and durations.
Record discrepancies and whether the existing main workflow ran at that SHA.
Account for the different main toolchain, cache, profiles and goals.
Remove temporary clones and downloaded artifacts when finished.

Result:

## Evidence before merge

The controlled shell trial passed core, viewer failure and checkout failure cases.
Actionlint including ShellCheck passed.
The existing [main run](https://github.com/apache/causeway/actions/runs/52781650445) at `295bd30a981c12d6cc79f16110f6a163f00936f0` passed with Zulu 27.0.1.1 and Maven 4.0.0-rc-7 on x64.
It reported 186 modules in 16 minutes 5 seconds using parallel install, the module-all profile and a configured Maven cache.

At review time both hosted events were pending default-branch availability.

Both local Docker commands passed at that same main SHA with Linux ARM64, Temurin 21.0.13.1, Maven 3.9.13 and independent fresh repositories.
Both used `docker.io/danhaywood/apache-causeway-build-image@sha256:6dcf151f55389a8823a8de87b453ecd81371be04d07a0742a785f97100d38c3a`.
Core clean verification completed 165 modules in 6 minutes 8 seconds.
Combined clean verification at viewer `c081e904a4f` completed 176 modules in 6 minutes 39 seconds with 398 foundation and 15 HTMX Node passes and eight confirmed Java test modules.
These Maven timings exclude bootstrap and validation and do not establish a speed advantage across different machines and reactors.
The workflow summary step processed both local logs and handled a missing log during a simulated checkout failure.

## Manual dispatch — 2026-12-31

[Run 52922273799](https://github.com/apache/causeway/actions/runs/52922273799) passed on main at `d4ffb17367b94f5bd41f09023e037b6f9a4de3d9`.
Both downloaded artifacts matched independent local builds at that SHA on module order during validation and verification, Java test totals and tool versions.
The hosted jobs ran on Linux AMD64 and local Docker ran on Linux ARM64.
All four used the same 1.1.0 index digest recorded above, Temurin 21.0.13.1, Maven 3.9.13, Node 26.15.1 and npm 11.21.3.

| Artifact | Modules | Hosted job | Hosted clean verify | Local clean verify | Java tests reported | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| [container-core-1](https://github.com/apache/causeway/actions/runs/52922273799/job/163844992908) | 165 | 15:53 | 14:48 | 06:35 | 3106 | 74 |
| [container-viewer-1](https://github.com/apache/causeway/actions/runs/52922273799/job/163844993282) | 176 | 17:43 | 16:32 | 07:10 | 3240 | 74 |

Times are minutes and seconds.
The Java totals sum Maven test summaries and include skipped tests.
No failures or errors were reported.
Only the combined scope used viewer `c081e904a4f697d5188e88d4d9c9276ffe0e0e35`.
Both combined runs confirmed all eight viewer Java test modules, 398 foundation Node passes and 15 HTMX Node passes.

The [existing main workflow](https://github.com/apache/causeway/actions/runs/52922149209) also passed at the same SHA.
Its parallel install reported 186 modules in 14:24 with Zulu 27.0.1.1, Maven 4.0.0-rc-7, module-all and the configured Maven cache.
The different goals, profiles and environments preclude a direct speed comparison.

Scheduled execution and its corresponding artifact and same-revision comparisons remain *unverified* for task 2.2.
