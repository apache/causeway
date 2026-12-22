# Independent review of separate-dependency-update-streams

Reviewed the Causeway parent from baseline `758ef25c3ac`, the parent of proposal `e5e0ffe9cb7`, through `8a5333f6e36`.
This refresh extends the initial review of `1472062703b`.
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

I compared the six commits, reviewed the artifacts against the existing integration contract, inspected the root update configuration and checked both gitlinks.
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

Tasks 1.2 and 3.2 in `openspec/changes/separate-dependency-update-streams/tasks.md:4,16` remain open.
Collect successful post-extraction core discovery logs for both ecosystems and confirm the parent pin after both types of child merge.
The recorded candidate build supplies local integration evidence only.
Alert and security PR settings still require administrator confirmation.
No further findings.
