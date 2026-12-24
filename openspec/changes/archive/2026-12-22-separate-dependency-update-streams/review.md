# Independent review of separate-dependency-update-streams

Reviewed the Causeway parent from baseline `758ef25c3ac`, the parent of proposal `e5e0ffe9cb7`, through `a08c754b54e`.
This refresh extends the reviews of `1472062703b` and `8a5333f6e36`.
The index and worktree were clean before this report.
Viewer implementation review belongs to the companion change.

## Regressions introduced by this change

No findings.
The contributor instructions in `antora/components/conguide/modules/ROOT/pages/building-apache-causeway.adoc:367–416` distinguish automatic viewer baseline maintenance from deliberate parent pin updates.
The parent workflows and Dependabot settings remain unchanged.
Both revisions record viewer gitlink `c081e904a4f697d5188e88d4d9c9276ffe0e0e35`.

## Pre-existing defects

No confirmed findings.
Successful pre-extraction update jobs alone cannot establish current Maven coverage after extraction.

## Verification and open questions

I compared the eight commits, reviewed the artifacts against the existing integration contract, inspected the root update configuration and checked both gitlinks.
The tracked inventory contains 195 POMs including two archived fixtures.
Strict OpenSpec validation and Git whitespace checks passed.
I did not rerun the combined Maven build or query GitHub.

The fresh-checkout gap in the initial instructions is resolved by `722d049c2f4`.
The guide at `antora/components/conguide/modules/ROOT/pages/building-apache-causeway.adoc:389–401` initialises the child, fetches the published candidate and verifies the full SHA before either build.
I checked Bash syntax and exercised the snippet with stubbed Git and Maven commands.
Missing, abbreviated and mismatched hashes stopped before Maven and an exact match reached both calls.
This simulation did not exercise the remote.

Task 3.1 now has a comparison in `openspec/changes/separate-dependency-update-streams/evidence.md:29–39`.
Viewer PR #5 identifies the repository, target branch, two affected workflows and passing verification.
The core comparison documents earlier Maven and Actions jobs and their corresponding declarations.
That evidence supports the comparison without establishing post-extraction discovery.

### Accepted checks

The maintainer accepted tasks 1.2 and 3.2 on 2026-12-22 based on the record in `openspec/changes/separate-dependency-update-streams/evidence.md:47–70`.
For 1.2 the fresh checkout without viewer sources retained weekly root Maven and Actions configuration, labels, limit and core manifests.
Earlier successful jobs and the viewer update provide corroboration.
The passing parent PR checks establish build health only.

For 3.2 the recorded GitHub test merge refs for dependency PR #5 (`6a2e588`) and baseline PR #17 (`10cc9f6`) each left the parent HEAD and index pins at `c081e90`.
These simulated merge results demonstrate independent checkout movement.
The 176-project combined build exercised a separately selected candidate, not either merge ref.
I checked the recorded evidence and parent revision without repeating the disposable clone tests.

### Follow-up monitoring

Neither viewer PR had actually merged when the evidence was recorded.
The first post-extraction weekly Maven and Actions discovery runs were also pending.
Observe those jobs and the pin after actual merges as routine follow-up under the accepted disposition.
Alert and security PR settings remain unknown pending administrator confirmation.
No additional findings remain open for this change.
