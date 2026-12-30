# Independent review of consolidate-local-builds

Reviewed `295bd30a981` through `1c8f8710572` on the step 3d branch.
The baseline is the parent of proposal `36904072b84`.
The worktree was clean before review.
The scope includes implementation `4432ccae00a`, contributor guidance `be3b1704186` and verification evidence `1c8f8710572`.

## Regressions introduced by this change

No findings.
The install path in `build.sh:30-40` and `build.sh:60-98` uses working files and the dedicated mount only for development.
Verification retains the pin check, committed archives and fresh repository.
The existing GitHub workflows do not invoke the updated local runner.

## Pre-existing defects

No findings in the reviewed paths.

## Verification and open questions

No unmet requirements identified.
I checked indexed source selection and the completion marker in `scripts/local/stage-install.py:27-54`, shared bootstrap and goal selection in `scripts/ci/verify-container.sh:24-69`, and native and Docker instructions in `antora/components/conguide/modules/ROOT/pages/building-apache-causeway.adoc:140-251`.
Strict OpenSpec validation, Git whitespace checks, Bash syntax checks and all nine offline launcher tests passed.

I compared the Docker trial revision `6feada310da` with the reviewed tree and found no differences in the launcher, staging helper or runner.
I inspected the successful install, repeated viewer install, offline BOM consumer, both clean verification, native Commons and marker logs.
The plugin inode and change time matched across installations.
The failed bootstrap log retained the phase and nonzero status.
The verification evidence and limits appear in `manual-tests.md:90-109`.

I did not repeat the full Docker builds or native Maven trials.
IntelliJ GUI import and native AMD64 execution remain unverified.
