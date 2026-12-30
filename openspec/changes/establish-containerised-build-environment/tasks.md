## 1. Prepare the independent build image

- [x] 1.1 In `apache/causeway-build-image`, document image ownership, licences, supported platforms, registry and version policy.
- [x] 1.2 Pin a Linux base and tool versions, install the JVM, frontend and browser prerequisites and run as a non-root user.
- [x] 1.3 Add image CI checks for tool versions, headless browser libraries and absence of preloaded browsers or Causeway artifacts, and configure Dependabot for image and workflow dependencies.
- [x] 1.4 Provide a versioned publication workflow separated from PR checks and verify an anonymous pull of the reviewed image digest.

## 2. Integrate the image in core

- [x] 2.1 Record the tested digest and add launcher checks for Docker availability, supported platform and image resolution without tag fallback.
- [x] 2.2 Implement `./build.sh verify` and its `--viewer` option with committed source staging, gitlink validation and actionable checkout diagnostics.
- [x] 2.3 Isolate the writable workspace, home and Maven repository, bootstrap the supplemental model and run validation and clean verification in the selected scope.
- [x] 2.4 Capture source identities, tool versions, selected modules, test results and failure status, retaining diagnostics through cleanup.

## 3. Demonstrate repeatable verification

- [x] 3.1 Exercise core alone with absent and present viewer sources and an ignored marker, and check native Maven selection still works.
- [x] 3.2 Exercise combined verification at the pin and check that a missing or mismatched checkout fails before Maven without modifying Git state.
- [x] 3.3 Test unavailable image, bootstrap and test failures, checking nonzero exits, phase diagnostics and cleanup.
- [x] 3.4 Repeat both clean builds from a separate checkout with dummy host settings and cache entries, confirming the builds cannot consume them.
- [x] 3.5 Document both commands, evidence, network and platform prerequisites, digest updates and recovery in the contributor guide.
