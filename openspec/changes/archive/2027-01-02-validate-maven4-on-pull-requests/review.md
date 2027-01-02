# Independent review of validate-maven4-on-pull-requests

I compared framework baseline `480e7f701ce` with `86312efc2a0`, including proposal `24fc4391473`, implementation `897d2707c29` and the tasks and manual test pack.
There were no uncommitted changes to the reviewed files.
I excluded the unrelated local Web Components checkout difference.

## Regressions introduced by this change

No findings.
The BOM retains one managed version at `bom/pom.xml:1546-1550` and the UI test module retains one versionless test dependency at `viewers/wicket/ui-test/pom.xml:52-56`.
I found no change to the runtime dependency scope.

## Pre-existing defects

No unresolved findings in scope.
The baseline declared Wicket tester twice at `bom/pom.xml:1506,1554` and `viewers/wicket/ui-test/pom.xml:54,62`.
Maven 3.9.13 warned but completed validation while Maven 4.0.0-rc-7 rejected the two models.
The implementation removes these duplicates.

## Verification and open questions

I ran strict OpenSpec change validation, actionlint, the local Ruby event matrix assertions and Git whitespace checks for the commit range, working tree and index.
All passed.
I inspected the manual scenarios and Maven logs and compared the two corrected POMs with the temporary build checkout byte for byte.

Both corrected validation logs show all 188 projects completing without a duplicate Wicket tester diagnostic.
The Mockito download succeeded and the scoped Wicket build passed test compilation and verification, reporting 123 UI tests with three skips and no failures or errors.

The Java steps in `.github/workflows/ci-v4-verify.yml:64-96` select the same Maven 4 release for both events.
A pull request runs validation before Maven 3.9.13 setup, Mockito resolution and the artifact build at `.github/workflows/ci-v4-verify.yml:110-143`.
No step overrides the default success condition following failed validation.
The event checks ignore the contributor branch name, including a branch named main.
Main pushes retain Maven 4 and the JavaScript leg selects no Maven steps.
The existing script uses the selected executable from PATH at `scripts/ci/build-artifacts.sh:165-170`.

The full Maven 4 verification was still running when I reviewed the logs.
Hosted execution of both setup actions and GitHub failure propagation remain unverified as recorded in MT-3.
No open requirement gap was found.
