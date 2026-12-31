# Step 3f manual tests

Use disposable core and build-image clones with Bash, Git, Docker, a non-root user and network access for dependencies.
Run the launcher from core, including once in a linked worktree with spaces in its path.
Use the [contributor guide](../../../../antora/components/conguide/modules/ROOT/pages/building-apache-causeway.adoc) for the local ID override.
Use the adopted `./build.sh` launcher for all four commands.
Unset `CAUSEWAY_LOCAL_IMAGE` and discard the test checkouts and their caches after testing.

## MT-1 — Versioned image commands

**Given** the matching image branch and Docker on Linux arm64 and amd64 or with emulation.

**When** running the following in the image checkout for each architecture.

```bash
arch=arm64
docker build --platform linux/$arch -t causeway-build-image:trial src/main/docker
docker run --platform linux/$arch --rm --network none -i causeway-build-image:trial bash < src/main/scripts/smoke.sh
docker run --platform linux/$arch --rm --network none causeway-build-image:trial causeway-build --interface
```

**Then** shell execution and offline command checks pass and the probe prints `1`.

Result:

## MT-2 — Versioned image commands and observable build outcomes

**Given** the core launcher and the offline Docker double in `scripts/local/test-build-image.sh`.

**When** running `bash scripts/local/test-build-image.sh` and trying `CAUSEWAY_LOCAL_IMAGE=latest ./build.sh verify`.

**Then** the harness passes and a mutable tag is rejected.
Missing or incompatible images fail before staging with the image identity and required version.
The probe failure returns 125 and the staging failure returns 42 without starting Maven.
A launcher edited during execution preserves the original success or failure status and leaves a diagnostic log.

Result:

## MT-3 — Isolated input handling for verification

**Given** a disposable worktree with the committed viewer initialised and the local image ID exported.

**When** putting invalid XML in both working POMs, touching `.build/viewer-webcomponents` and placing a corrupt snapshot under `.build/maven-repository`, run `./build.sh verify` and `./build.sh verify --viewer`.
Use a PATH containing Bash, Git, Docker and standard shell utilities without Java, Maven, Node or Python.

**Then** both builds use the committed POMs, leave the invalid files intact and ignore the marker and cache.
Only the second build selects the viewer and reports its pinned revision.
Moving the viewer to another commit or removing the checkout stops combined verification before Maven.

Result:

## MT-4 — Isolated input handling for installation

**Given** a standalone clone with valid POMs and an unstaged XML comment appended to `commons/src/main/resources/org/apache/causeway/commons/io/prettyprint.xslt`.

**When** running `./build.sh install`, then creating a viewer branch and staging `htmx/src/main/resources/local-trial.txt` with text `index`, overwrite that file with `working` and run `./build.sh install --viewer`.
Keep the restricted PATH from MT-3 and record the inode and modification time of a cached Maven plugin JAR between builds.

**Then** the Commons JAR contains the comment, the HTMX JAR contains `working` and the log shows the development viewer revision.
The plugin remains unchanged and cache files belong to the host account.
With native Maven and JDK 21, import `org.apache.causeway:causeway-bom:4.0.0-SNAPSHOT` and depend on `org.apache.causeway.commons:causeway-commons:4.0.0-SNAPSHOT` in a sample consumer.
Compile a class calling `org.apache.causeway.commons.internal.base._Strings.isNullOrEmpty("trial")` with `mvn -Dmaven.repo.local="$PWD/.build/maven-repository" -f ../consumer/pom.xml compile`.
Allow network access to resolve third-party dependencies.

Result:

## MT-5 — Isolated input handling for staging failures

**Given** the offline tests in MT-1 and MT-2 and a disposable clone.

**When** adding an untracked sentinel, deleting a tracked file and running the following from core.

```bash
{ git ls-files --stage -z && printf '\0'; } |
  docker run --rm -i --network none --mount "type=bind,src=$PWD,dst=/source,readonly" \
    "$CAUSEWAY_LOCAL_IMAGE" causeway-build v1 stage core | tar -tf -
```

**Then** the list excludes the sentinel, deleted file, viewer and local cache and ends in `.build/install-ready`.
The offline cases reject conflicts, escaping symlinks, traversal and incomplete transfers before Maven runs.

Result:

## MT-6 — Observable build outcomes

**Given** the offline smoke fixtures, MT-3 logs, yq v4 and JDK 21 with Maven.

**When** checking the viewer log and running `scripts/local/test-container-workflow.sh` and `python3 scripts/ci/check-optional-modules.py`.

**Then** the summary step recognises the image, revisions, platform, tools, timing, reactor and test results.
The smoke fixtures fail combined verification for invalid expectations, absent or skipped Java reports and missing Node executions.
The workflow failure harness and native selection checks pass.

Result:

## MT-7 — Versioned image commands after publication

**Given** a reviewed multi-platform digest and a clean candidate checkout with the proposed lock committed.

**When** pulling the digest anonymously for both architectures and repeating MT-3 and MT-4 on clean inputs with the override unset.

**Then** the logs show the published digest and the same build outcomes.
Reverting the adoption commit in a disposable checkout restores the original launcher, helpers and digest as a unit.

Result:

## Local trial evidence

On 2026-12-31 the image from `apache/causeway-build-image` commit `10d1bea` passed offline smoke tests on Linux arm64 and emulated amd64.
The arm64 local image ID was `sha256:eff8985c5b81643b026de63079d2fbc31bfa92fab941b60187ad92e9acd8e569`.
A disposable clone and linked worktree used the launcher and expectations from `cb9bbcb3228` with host build tools excluded from PATH.

| Trial | Final Maven time | Result |
|---|---|---|
| Core verify | 8m 51s | 165 modules passed |
| Viewer verify | 9m 30s | 176 modules passed, including evidence for two Node executions and eight Java modules |
| Core install | 3m 21s | Edited Commons resource present |
| Viewer install | 3m 19s | Current viewer branch and unstaged resource present |

The initial cache check looked for the old install plugin version.
Checking the actual 3.2.0 JAR confirmed the same inode and change time across installs.
Maven 3.9.13 initially rejected third-party metadata from Maven 3.10.2 offline.
The native consumer compiled with network access and compiled again offline after moving the previous output aside.
The existing 3e summary parsed both verification logs locally.
The offline workflow harness and native module selection checks passed.

## Published image evidence

The [publication run](https://github.com/apache/causeway-build-image/actions/runs/52942182153) tested and published both platforms from `d45ecd7` under `v1.3.0`.
Anonymous pulls of the [committed digest](../../../../scripts/ci/build-image.lock) and offline interface probes passed for linux/amd64 and linux/arm64.
Four separate clean arm64 clones at `10feba24198` used the committed digest without an override.
Core and combined verification passed in 9m 03s and 9m 44s respectively.
Combined verification confirmed two Node suites and eight Java modules.
Core and combined installation passed with independent empty caches in 3m 09s and 4m 04s respectively.
Reverting the adoption commit in a disposable worktree reproduced the previous tracked tree exactly.
The launcher harness, workflow failure harness and native reactor selection checks passed.
