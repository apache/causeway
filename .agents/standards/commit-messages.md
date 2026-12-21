# Branches and commit messages

Use the Causeway issue key for an issue branch, optionally followed by a short lowercase hyphenated description, for example `CAUSEWAY-4050-object-visibility`.
Prefix commits on that branch with the issue key alone, as in `CAUSEWAY-4050: enforces object visibility`.
Omit the prefix on other branches unless the user specifies an issue.

Keep the entire summary within 72 characters.
Complete the sentence “This patch, if applied, …” with a lowercase third-person present tense verb and omit the final period.
Separate any body from the summary with a blank line and explain useful context.
Omit CI tags.

## OpenSpec implementation commits

Follow the [workflow standard](openspec-workflow.md).
Put one kind immediately after the optional issue prefix and restate it on the first body line.
For additions, mention whether the new functionality is used yet.

| Example | Meaning |
|---|---|
| `CAUSEWAY-4050: (refactor) extracts visibility evaluation` | Preserves behaviour |
| `CAUSEWAY-4050: (new) adds an object visibility check` | Adds functionality while preserving existing behaviour |
| `CAUSEWAY-4050: (change) enforces visibility during lookup` | Changes existing behaviour |

Workflow commits for proposals, tasks, manual tests, review and archive carry no kind tag.
For example, use `CAUSEWAY-4050: proposes enforce-object-visibility` or `records implementation review`.
Shorten a long change name in the summary if needed and give the full name in the body.
