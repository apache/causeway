# CAUSEWAY-4097 manual tests

Use JDK 27, a populated dependency cache or Maven Central access and a checkout of the change.
Set `MVN3` and `MVN4` to the absolute Maven 3.9.13 and 4.0.0-rc-7 executables.
Run the commands from the framework root.

## MT-1 Wicket tester dependency ownership

**Given** the corrected BOM and Wicket UI test POM, inspect the dependency declarations.

**When** checking both models and running the Wicket tests, use the following commands.

```sh
grep -B1 -A2 '<artifactId>wicket-tester</artifactId>' bom/pom.xml viewers/wicket/ui-test/pom.xml
"$MVN3" -B -Dmodule-all validate
"$MVN4" -B -V -Dmodule-all validate
"$MVN3" -B -Dmodule-all -Dmaven.compiler.proc=full -pl viewers/wicket/ui-test -am verify
```

**Then** the BOM has one entry at `${wicket.version}` and the UI test module has one test-scoped entry without a version.
Both models validate without duplicate dependency diagnostics and the Wicket UI tests pass.

Result:

## MT-2 Maven compatibility on pull requests and main — rejected model

**Given** the original POMs at `480e7f701ce`, use a disposable local clone.

**When** comparing the same reactor on both versions, run these commands separately.

```sh
scratch=$(mktemp -d)
git clone --local . "$scratch/core"
git -C "$scratch/core" checkout --detach 480e7f701ce
(cd "$scratch/core" && "$MVN3" -B -Dmodule-all validate)
(cd "$scratch/core" && "$MVN4" -B -V -Dmodule-all validate)
```

**Then** Maven 3 warns and succeeds, while Maven 4 exits unsuccessfully with duplicate Wicket tester errors in both POMs.
Discard only the disposable clone after the test.

Result:

## MT-3 Maven compatibility on pull requests and main — hosted checks

**Given** a pull request to main, inspect the Java job in the verification workflow.
Hosted execution remains *unverified* until GitHub runs the workflow.

**When** a valid PR runs, including one from a fork branch called main, check the validation and build version logs.
Compare a run with the duplicates from MT-2 and a push to main.

**Then** the valid PR validates all modules on Maven 4 before running the full Maven 3 build.
The invalid PR fails validation before Mockito setup.
Main uses Maven 4 for Mockito setup and the full build.
The JavaScript job runs no Maven steps.

Result:
