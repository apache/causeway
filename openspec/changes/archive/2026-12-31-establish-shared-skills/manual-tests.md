# Shared skills seed checks

Use Git and a shell with local clones of Apache Causeway and apache/causeway-agent-skills.
Run from the shared repository's initial commit and set `core` to the absolute path of the core checkout.
No Java build, harness login or running application is required.

## MT-1 — Traceable shared skill source

**Given** the recorded baseline in the shared README.

**When** running the following commands and inspecting the import table and contribution instructions.

```sh
baseline=bd3abfa79e3634bd827080e2f7d7e6a5062b033f
for dir in skills standards; do
    test "$(git rev-parse "HEAD:$dir")" = "$(git -C "$core" rev-parse "$baseline:.agents/$dir")" || exit 1
done
git ls-files skills standards
git -C "$core" diff --exit-code "$baseline" -- .agents/skills .agents/standards
```

**Then** both tree comparisons succeed and the inventory includes nine skill definitions, two router resources, one review interface file and two standards.
The README explains the local workflow and how to propose a shared fix.
LICENSE, NOTICE and the OpenSpec MIT text are present.

Result:

## MT-2 — Consumer-owned project instructions

**Given** a disposable repository outside both source trees.

**When** preparing the fixture below and following the eight routes from the copied router.

```sh
sample=$(mktemp -d)
git init -q "$sample"
printf '%s\n' 'Run the local smoke test with ./smoke.sh.' > "$sample/AGENTS.md"
mkdir "$sample/.agents"
cp -R skills standards "$sample/.agents/"
cat "$sample/.agents/skills/openspec/SKILL.md"
cat "$sample/AGENTS.md"
```

**Then** every routed name matches a local skill directory and its front matter.
Both router resources resolve relative to the router and both standard links resolve relative to their containing files.
References beginning with `.agents/` resolve from the sample root.
The review metadata names `openspec-review` and the workflow delegates validation to the unchanged local instructions.
Discard only the disposable fixture after inspection.

Result:

## Verification scope

The import and static consumer checks were exercised locally.
Live discovery in Codex and Pi remains *unverified* until the consumer pilot in step 3.
