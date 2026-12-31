## 1. Package the image commands in apache/causeway-build-image

- [x] 1.1 Add the versioned executable, help and offline compatibility probe while retaining existing shell invocations.
- [x] 1.2 Package network-disabled working-tree staging with index, path, symlink, deletion and completion checks.
- [x] 1.3 Move Maven bootstrap, profile selection, install and verification goals, logging and phase diagnostics into the image.
- [x] 1.4 Move viewer evidence checks into the image with a validated input format for revision-specific suite expectations.
- [x] 1.5 Port the procedure tests and exercise the interface on both supported architectures through the image build and publication contexts.

## 2. Exercise the host boundary in apache/causeway

- [x] 2.1 Supply the current viewer expectations as data and introduce a trial shim with immutable image selection, Git transport, scoped mounts and exit propagation.
- [x] 2.2 Test missing and incompatible images, unavailable viewers, failed transfers, missing test reports and mid-run launcher edits.
- [x] 2.3 Exercise all four commands with a local image ID, linked worktrees and a standalone clone without host Python, Java, Maven or Node on the launcher path.
- [x] 2.4 Check tracked edits, cache reuse, downstream consumption, host ownership and verification isolation with sentinel files and invalid local POMs.

## 3. Adopt the reviewed image

- [ ] 3.1 Verify anonymous access to the published multi-platform digest and repeat the four trials from clean inputs.
- [ ] 3.2 Switch the root launcher and lock together, remove duplicate executable procedures and retain host contract tests.
- [x] 3.3 Check the unchanged 3e summary and failure harness against the new logs and confirm native Maven selection still works.
- [x] 3.4 Document the command contract, prerequisites, local trials, compatible digest updates and paired rollback in both repositories.
