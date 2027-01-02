# Primer documentation checks

These checks cover the requirement “Discoverable guidance on data loading” and the User Guide changes in `208ad7bef7f`.
Use the rendered User Guide from this branch.
For a local preview, run the following from the repository root with Antora, Git and the Causeway UI bundle available.
Set `UI_BUNDLE` to the absolute path of the bundle zip.
Other components are omitted, so unrelated cross-component links will be unresolved.

```sh
preview=$(mktemp -d)
git archive HEAD antora/components/userguide | tar -xf - -C "$preview"
git -C "$preview" init -q
git -C "$preview" add antora
git -C "$preview" commit -qm preview
cat > "$preview/site.yml" <<EOF_SITE
site:
  title: Causeway
  start_page: userguide::about.adoc
content:
  sources:
    - url: $preview
      branches: HEAD
      start_path: antora/components/userguide
ui:
  bundle:
    url: $UI_BUNDLE
output:
  dir: $preview/html
EOF_SITE
antora "$preview/site.yml"
echo "$preview/html/userguide/latest/about.html"
```

Discard the temporary preview directory after inspection.

## MT-1 Find the chapter from a performance problem

**Given** the rendered introduction, Domain Entities, Properties, Collections & Actions and Events.

**When** following the primer link in each page body and in the navigation.

**Then** each leads to Application Priming Hooks — Optimising Data Loading.
The JPA link opens the N+1 section and the subscriber link opens the decision guidance.

Result:

## MT-2 Follow the example

**Given** the chapter at `application-priming-hooks.html`.

**When** following the invoice example from the query to the registrar.

**Then** approval and display both use `loadRelated`.
The text explains the assumptions behind 21 queries for 20 lines, a possible collection query, SQL comparison and when to use a subscriber.
Follow the observability link and its return link to check existing navigation.

Result:

The examples compiled with temporary domain classes.
Actual SQL counts for a running invoice application are *unverified* and depend on the mappings and cache state.
