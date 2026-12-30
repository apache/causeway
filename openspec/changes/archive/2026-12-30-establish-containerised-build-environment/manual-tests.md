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

**Then** the non-root smoke test reports the expected tools, loads the headless browser libraries and finds a writable cache directory without a preloaded browser or Causeway artifacts.

For pre-publication trials set the following in the core terminal.

```bash
export CAUSEWAY_LOCAL_IMAGE=$(docker image inspect causeway-build-image:local --format '{{.Id}}')
```

After publication unset the override and confirm an anonymous pull from core.

```bash
unset CAUSEWAY_LOCAL_IMAGE
image=$(git show HEAD:scripts/ci/build-image.lock)
endpoint=$(docker context inspect --format '{{.Endpoints.docker.Host}}')
DOCKER_HOST="$endpoint" DOCKER_CONFIG=$(mktemp -d) docker pull "$image"
```

Repeat MT-2 and MT-3 on each supported platform with the published pin.
The full index digest must match on both platforms.
Check the registry path and digest against the publication record.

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

## MT-4 — Viewer-managed Chromium

[Isolated verification](specs/containerised-build-verification/spec.md#requirement-isolated-verification)

**Given** a disposable Linux container running the candidate image as its default user, with a clean core checkout and its pinned viewer under `viewers/webcomponents`.
Allow public Maven, npm and Playwright browser downloads.
Use the same writable home for the whole test.

**When** running the following inside the container from the core root.

```bash
set -e
test ! -e "$HOME/.cache/ms-playwright"
mvn -B -ntp -f supplemental-model/pom.xml install
mockito=$(mvn -B -ntp -q -f core/internaltestsupport/pom.xml help:evaluate -Dexpression=mockito.version -DforceStdout)
mvn -B -ntp -N dependency:get "-Dartifact=org.mockito:mockito-core:$mockito" -Dtransitive=false
mvn -B -ntp -T 4 -DskipTests install
cd viewers/webcomponents
export PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD=1
./sample-htmx-petclinic/test.sh --install-browser -B -ntp
./sample-vue-petclinic/test.sh --install-browser -B -ntp
```

**Then** the Java CLI from the viewer test classpath installs matching Chromium in the container cache.
The environment variable suppresses automatic Firefox and WebKit downloads when the Java client starts.
Confirm all four browser suites run, including the secured HTMX and Vue variants.
No host browser, executable override or global Playwright installation is required.
Discard the container after inspection.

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
The [v1.0.0 publication](https://github.com/apache/causeway-build-image/actions/runs/52744039247) succeeded with the earlier Playwright base.
See the subsequent verification record for the replacement.

## Temurin replacement verification — 2026-12-30

Build-image commit `f80404a` passed offline smoke tests and a Java Playwright Chromium launch on native ARM64 and emulated AMD64.
On ARM64 the image size fell from 4.23 GB to 1.52 GB.
An initial ARM64 run installed core at `3e36ad572e4` and then failed to find the removePet action in the HTMX disposable owner test.
The final ARM64 container reused the Maven repository from that run and started with an empty browser cache and fresh sources.
All 24 HTMX and 16 Vue tests passed with pinned viewer `c081e904a4f`, including both secured variants.
The earlier failure did not recur and its cause remains unknown.
The cache contained Chromium revision 1243, its headless shell and FFmpeg only.

## Published 1.1.0 verification — 2026-12-30

The [version verification](https://github.com/apache/causeway-build-image/actions/runs/52755501431) and [publication](https://github.com/apache/causeway-build-image/actions/runs/52755501379) passed at build-image revision `be78ac8` on native Linux amd64 and arm64.
An empty Docker configuration resolved the public index and pulled the following committed reference anonymously.

```text
docker.io/danhaywood/apache-causeway-build-image@sha256:6dcf151f55389a8823a8de87b453ecd81371be04d07a0742a785f97100d38c3a
```

The offline ARM64 smoke test reported Temurin 21.0.13.1, Maven 3.9.13, Node 26.15.1 and npm 11.21.3.

Two disposable ARM64 clones at `77225068b81` used the published digest with no local override.
The core clone rejected a missing viewer before Maven and then passed all 165 modules with `./build.sh verify`.
The combined clone at viewer `c081e904a4f` passed all 176 modules with `./build.sh verify --viewer`, including 398 foundation and 15 additional Node tests.
Both clones stayed clean, used distinct Maven repositories and left the invalid host settings and sentinel intact.
All five offline launcher tests and all twelve native Maven selection checks passed.
Full native amd64 Maven verification remains *unverified*.
