# Container verification checks

Use Git, Bash, Python 3, Docker with a Linux engine, and a disposable clone of each repository.
Use the core checkout for all commands except the image smoke test.
Allow public dependency downloads.
Do not provide private settings or release credentials.
Retain the log paths printed by the launcher until comparison is complete.
Remove temporary clones, test settings and logs after inspection.

## MT-1 — Toolchain and publication

[Repeatable image selection](specs/containerised-build-verification/spec.md#requirement-repeatable-image-selection)

**Given** a reviewed image checkout and a Linux arm64 or amd64 engine.

**When** running these commands in the image repository.

```bash
docker build -t causeway-build-image:local src/main/docker
docker run --rm --network none -i causeway-build-image:local bash < src/main/scripts/smoke.sh
docker run --rm --network none --user root causeway-build-image:local test ! -e /root/.m2/repository/org/apache/causeway
```

**Then** the smoke test reports the expected tools, renders a static page with headless Chromium as a non-root user and finds no Causeway cache.

For pre-publication trials set the following in the core terminal.

```bash
export CAUSEWAY_LOCAL_IMAGE=$(docker image inspect causeway-build-image:local --format '{{.Id}}')
```

After publication unset the override and confirm an anonymous pull from core.

```bash
unset CAUSEWAY_LOCAL_IMAGE
image=$(git show HEAD:scripts/ci/build-image.lock)
DOCKER_CONFIG=$(mktemp -d) docker pull "$image"
```

Repeat MT-2 and MT-3 on each supported platform with the published pin.
The full index digest must match on both platforms.
The public pull remains *unverified* until publication.

Result:

## MT-2 — Explicit scope and isolated state

[Explicit reactor selection](specs/containerised-build-verification/spec.md#requirement-explicit-reactor-selection) · [Isolated verification](specs/containerised-build-verification/spec.md#requirement-isolated-verification)

**Given** a fresh core clone without submodules and a temporary home containing deliberately invalid Maven settings.

**When** running both scopes with the same image in the temporary environment.

```bash
(
  set -e
  git submodule status
  export DOCKER_HOST=$(docker context inspect --format '{{.Endpoints.docker.Host}}')
  export HOME=$(mktemp -d)
  echo "Disposable home: $HOME"
  mkdir -p "$HOME/.m2/repository/org/apache/causeway"
  echo invalid > "$HOME/.m2/settings.xml"
  touch "$HOME/.m2/repository/org/apache/causeway/host-only"
  ./build.sh verify
  git submodule update --init -- viewers/webcomponents
  mkdir -p .build
  touch .build/viewer-webcomponents
  ./build.sh verify
  ./build.sh verify --viewer
  git status --short
)
```

**Then** both ordinary runs exclude the viewer and the combined run includes its aggregator exactly once.
Check each log for the committed SHA, image identity, platform, tool versions, distinct empty repository, supplemental model install, Mockito agent resolution, validation and final clean verification.
Check the combined log for the gitlink SHA, viewer tests and Node summaries.
No build output or cache enters the checkout.
Repeat in an independent clone and compare identities and module lists.
For a native control run `python3 scripts/ci/check-optional-modules.py` with Maven and a supported JDK on the host.

Result:

## MT-3 — Input and failure handling

[Explicit reactor selection](specs/containerised-build-verification/spec.md#requirement-explicit-reactor-selection) · [Isolated verification](specs/containerised-build-verification/spec.md#requirement-isolated-verification) · [Repeatable image selection](specs/containerised-build-verification/spec.md#requirement-repeatable-image-selection)

**Given** a disposable clone with a clean pinned viewer checkout.

**When** running the offline regression tests and deliberately failing preflight and image resolution.

```bash
python3 scripts/ci/test-container-build.py
git -C viewers/webcomponents checkout --detach HEAD^
./build.sh verify --viewer
git submodule status
git submodule update --init -- viewers/webcomponents
CAUSEWAY_LOCAL_IMAGE=sha256:$(printf '%064d' 0) ./build.sh verify
```

**Then** the mismatched revision remains untouched until the explicit update.
The missing image fails with the requested ID and no fallback.
The offline fixtures also exercise an empty viewer directory, ignored edits, a missing public pin and failed bootstrap, validation and verification commands.
Check that failures exit nonzero, retain the failing phase or preflight diagnostic and leave no stopped build containers.

Result:

## Local verification record — 2026-12-30

The image source was `apache/causeway-build-image` at `91e6ba0749f090c094da38a4619434268669521e`.
The ARM64 trial used local Docker ID `sha256:6192191e1690794cab001025b10198a860ae95d68f000a935c961b642b071cec`.
This ID is local evidence only and cannot serve as the published multi-platform pin.
Both native ARM64 and emulated AMD64 smoke tests rendered a static page with Chromium 153.0.8010.12.
The toolchain reported JDK 21.0.10, Maven 3.9.13, Node 26.15.1 and npm 11.21.3.

| Scope | First disposable checkout | Second disposable checkout |
|---|---|---|
| Core | 165 modules passed without viewer at trial revision `96d4183cc18` | 165 modules passed with viewer and marker at `3f32d1475c5` |
| Combined | 176 modules passed at `3f32d1475c5` on retry | 176 modules passed at `3f32d1475c5` |

Both combined runs selected viewer `c081e904a4f697d5188e88d4d9c9276ffe0e0e35` and passed 398 foundation and 15 additional Node tests.
Module lists matched within each scope.
All four ARM64 runs used distinct Maven repository paths and left dummy host settings, sentinel files and Git status unchanged.
Docker retained no trial containers.

Initial clean trials exposed a missing Mockito agent in the commons test JVM.
The launcher now resolves the version from core and downloads that agent before validation.
A subsequent combined run failed when Maven Central truncated the Spring Data Relational 4.2.1 download.
A fresh invocation with no cache reuse succeeded.

Five offline tests and the native optional module checks passed.
Real Docker trials rejected a nonexistent image and a missing bootstrap project.
A separate clone rejected an uninitialised viewer, a mismatched revision and a missing public pin.
[Hosted image CI](https://github.com/apache/causeway-build-image/actions/runs/52734183957) passed native Linux arm64 and amd64 image builds, Chromium checks and cache checks at `91e6ba0`.
The Docker Hub destination is `docker.io/apache/causeway-build-image`.
Publication, anonymous digest retrieval and full native amd64 Maven verification remain *unverified*.
