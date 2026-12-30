# Independent review of establish-containerised-build-environment

I compared core baseline `12f98d6ddbc`, the parent of proposal `e6d82f38e71`, with `2d785e2fb10`.
The working tree and index were clean at the start of review.
I also inspected the Dockerfile, smoke checks, Dependabot configuration and workflows in `apache/causeway-build-image` at `be78ac8`.

## Regressions introduced by this change

No findings.
The launcher selects committed inputs without changing the native reactor, the submodule pin or existing core CI.

## Pre-existing defects

No findings in the reviewed paths.

## Verification and open questions

No unmet requirements identified.
I checked the three requirements against `build.sh:26-74`, `scripts/ci/build-image.lock:1` and `scripts/ci/verify-container.sh:21-52`.
Strict OpenSpec validation, Bash syntax checks for both scripts, the five offline tests in `scripts/ci/test-container-build.py` and Git whitespace checks passed.

I inspected the two ARM64 build logs and the missing-viewer diagnostic recorded in `manual-tests.md:190-196`.
The tested core revision `77225068b81` differs from the reviewed tip only in the change documents.
Both successful runs used the committed public digest and separate Maven repository paths.
Core selected 165 modules without a viewer.
The combined build selected 176 modules with viewer `c081e904a4f` and included the viewer aggregator once per Maven phase.
The Node suites passed 398 and 15 tests respectively.
Both temporary clones remained clean and the temporary host Maven directory contained only the invalid settings and the sentinel.

I reviewed the supplied evidence without repeating Docker builds, publication or browser acceptance tests.
Native amd64 image smoke checks are recorded, but full native amd64 Maven verification remains unverified.
The earlier intermittent HTMX failure in `manual-tests.md:173-177` did not recur on the final candidate and its cause remains unknown.
