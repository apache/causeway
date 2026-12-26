# 08 — Diagrams

Visual summaries of this analysis. Each diagram exists in two forms:

- **SVG** rendered by Graphviz from the editable sources in [`diagrams/`](diagrams/) (`dot -Tsvg`);
- **Mermaid** source below the image, for editing directly on GitHub or in any Mermaid-capable viewer.

Colour code used throughout: <span style='color:#2d6a2d'>green</span> = landed / migrated, <span style='color:#b8860b'>yellow</span> = planned, <span style='color:#b85450'>red</span> = not yet (includes a security addition, see below), <span style='color:#4a6fa5'>blue</span> = existing infrastructure (metamodel/applib), <span style='color:#9673a6'>purple</span> = UI layer.

## 1. Architecture — module placement and dependencies

![Architecture](diagrams/architecture.svg)

The hull (`core/hull`, artifact `causeway-core-hull`) landed with CAUSEWAY-4086 depending only on
`causeway-applib` and `causeway-core-metamodel`, keeping the acyclic chain
`core/runtimeservices → core/hull → core/metamodel` intact. The GraphQL viewer is the first (and currently only)
client wired to it; the other three clients follow per the roadmap in [07-proposal.md](07-proposal.md) §4.
`ObjectFacade`, the previously planned next API layer, was considered and dropped (CAUSEWAY-4086; see [07-proposal.md](07-proposal.md) section 2) - no rich client fit.

<details><summary>Mermaid source</summary>

```mermaid
flowchart TB
    subgraph clients["Clients — all four delegate (or will delegate) to the hull"]
        graphql["GraphQL viewer<br/>viewers/graphql<br/>MIGRATED to hull (CAUSEWAY-4086)"]
        ro["RestfulObjects viewer<br/>viewers/restfulobjects<br/>not yet — Phase 4"]
        wicket["Wicket viewer<br/>viewers/wicket<br/>not yet — Phase 5"]
        wf["WrapperFactory<br/>core/runtimeservices<br/>not yet — Phase 3"]
    end
    subgraph hull["core/hull — causeway-core-hull — LANDED (CAUSEWAY-4086)"]
        objres["ObjectResolution<br/>isObjectVisible / resolveManagedObject<br/>USER-only visibility; empty result for<br/>stale-or-invisible (existence not disclosed)"]
        objfac["ObjectFacade — DROPPED (CAUSEWAY-4086)<br/>facade-first entry point;<br/>no rich client fit - see 07-proposal section 2"]
    end
    subgraph ui["UI layer (unchanged by this analysis)"]
        commons["viewers/commons<br/>UiProperty / menus / decorators<br/>NOT replaced by the hull"]
        webcomp["viewers/webcomponents<br/>broken — out of scope"]
    end
    metamodel["core/metamodel<br/>handles / Capability / MmVisibilityUtils"]
    applib["api/applib<br/>causeway-applib"]
    graphql -->|"delegates (migrated)"| objres
    ro -.->|"Phase 4"| objres
    wicket -.->|"Phase 5"| objres
    wf -.->|"Phase 3"| objres
    hull --> metamodel
    hull --> applib
    wicket -.-> commons
    classDef landed fill:#d5e8d4,stroke:#82b366
    classDef planned fill:#fff2cc,stroke:#d6b656
    classDef pending fill:#f8cecc,stroke:#b85450
    classDef meta fill:#dae8fc,stroke:#6c8ebf
    classDef ui fill:#e1d5e7,stroke:#9673a6
    classDef broken fill:#f5f5f5,stroke:#999999,color:#666666
    classDef dropped fill:#f5f5f5,stroke:#999999,color:#666666
    class graphql,objres landed
    class objfac dropped
    class ro,wicket,wf pending
    class metamodel,applib meta
    class commons ui
    class webcomp broken
```

</details>

## 2. Visibility enforcement — where we stand (CAUSEWAY-4050)

![Visibility enforcement](diagrams/visibility.svg)

Object-level visibility (CAUSEWAY-4050) is enforced only in the GraphQL viewer today, via the hull.
RestfulObjects, Wicket and WrapperFactory have **no** object-level visibility check; their fixes are later
phases and each is a separate approved security change (see [README — Security findings](README.md#security-findings)).
Note the semantics: only `InteractionInitiatedBy.USER` triggers enforcement — `FRAMEWORK` / `PASS_THROUGH`
skip the check by design — and stale-or-invisible resolves to an empty result so that existence is not disclosed.

<details><summary>Mermaid source</summary>

```mermaid
flowchart LR
    subgraph enforced["ENFORCED (via hull)"]
        graphql["GraphQL viewer<br/>via hull ObjectResolution:<br/>- asPojo resolvers deduped<br/>  (ObjectFeatureUtils + SimpleAction)<br/>- CommonMetaFetcher.visibleNavigableParent<br/>(fail-closed breadcrumbs)<br/>- CommonMetaFetcher.managedObject"]
    end
    subgraph notyet["NOT ENFORCED — fix in later phases"]
        ro["RestfulObjects viewer<br/>no object-level visibility check<br/>fix: Phase 4 — sign-off +<br/>new invisible-object scenario test<br/>(none exists today)"]
        wicket["Wicket viewer<br/>no object-level visibility check<br/>fix: Phase 5 — add e2e tests first,<br/>then adopt"]
        wf["WrapperFactory<br/>invoke() without visibility check<br/>fix: Phase 3 — sign-off +<br/>new tests"]
    end
    semantics["Semantics (CAUSEWAY-4050):<br/>- only InteractionInitiatedBy.USER enforces;<br/>FRAMEWORK / PASS_THROUGH skip by design<br/>- stale or invisible -> empty Optional:<br/>existence is not disclosed"]
    enforced ~~~ notyet
    notyet ~~~ semantics
    classDef landed fill:#d5e8d4,stroke:#82b366
    classDef pending fill:#f8cecc,stroke:#b85450
    classDef note fill:#fff2cc,stroke:#d6b656
    class graphql landed
    class ro,wicket,wf pending
    class semantics note
```

</details>

## 3. Duplication clusters (D1–D10) mapped onto the hull API

![Duplication clusters](diagrams/duplication.svg)

The ten cross-client duplication clusters from [06-duplication-map.md](06-duplication-map.md), each mapped to the
hull API that will absorb it. D1/D2 are landed for GraphQL (via `ObjectResolution`, incl. the asPojo
dedupe); the rest are planned.

<details><summary>Mermaid source</summary>

```mermaid
flowchart LR
    d1["D1  resolution by<br/>id / bookmark / ref"]
    d2["D2  object-level<br/>visibility check"]
    d3["D3  member consent<br/>(visibility / usability / validity)"]
    d4["D4  property value read"]
    d5["D5  property write / validate"]
    d6["D6  action parameter negotiation"]
    d7["D7  action invocation pipeline"]
    d8["D8  veto -> error mapping"]
    d9["D9  interaction context<br/>(initiatedBy + where)"]
    d10["D10  mixin member resolution"]
    subgraph hullapi["Hull API (doc 07)"]
        hres["ObjectResolution<br/>LANDED — GraphQL migrated;<br/>asPojo dedupe done (Phase 0)"]
        hma["MemberAccess<br/>PLANNED — Phase 1"]
        hact["ActionInvocation<br/>negotiate / execute<br/>PLANNED — Phase 2"]
        herr["InteractionErrors<br/>PLANNED"]
        hctx["InteractionContext<br/>PLANNED — Phases 1-5"]
        hlist["MemberListing<br/>PLANNED"]
    end
    d1 --> hres
    d2 -->|"UI-layer counterpart:<br/>UiObject.isVisible"| hres
    d3 --> hma
    d4 --> hma
    d5 --> hma
    d6 --> hact
    d7 --> hact
    d8 --> herr
    d9 --> hctx
    d10 --> hlist
    d10 -.-> hma
    classDef cluster fill:#dae8fc,stroke:#6c8ebf
    classDef landed fill:#d5e8d4,stroke:#82b366
    classDef planned fill:#fff2cc,stroke:#d6b656
    class d1,d2,d3,d4,d5,d6,d7,d8,d9,d10 cluster
    class hres landed
    class hma,hact,herr,hctx,hlist planned
```

</details>

## 4. Migration roadmap (phases 0–6)

![Migration roadmap](diagrams/roadmap.svg)

Order is GraphQL → WrapperFactory → RO → Wicket, chosen by test-gate strength (Wicket last, weakest gate).
Phases 3–5 include a security addition (object-level visibility where missing) and therefore require explicit
sign-off plus new tests; see [07-proposal.md](07-proposal.md) §4 for the full gate lists.

<details><summary>Mermaid source</summary>

```mermaid
flowchart LR
    p0["Phase 0<br/>DONE (CAUSEWAY-4086)<br/>- core/hull + ObjectResolution<br/>- GraphQL migrated<br/>- asPojo dedupe done<br/>- ObjectVisibility_IntegTest 6/6"]
    p1["Phase 1<br/>MemberAccess<br/>GraphQL delegates;<br/>~40 USER refs -><br/>InteractionContext"]
    p2["Phase 2<br/>ActionInvocation<br/>GraphQL mutations<br/>delegate"]
    p3["Phase 3<br/>WrapperFactory<br/>+ SECURITY: object-level<br/>visibility in invoke<br/>(sign-off + tests)"]
    p4["Phase 4<br/>RestfulObjects<br/>+ SECURITY: visibility<br/>(sign-off + scenario test)"]
    p5["Phase 5<br/>Wicket<br/>add e2e tests FIRST,<br/>then adopt + SECURITY"]
    p6["Phase 6<br/>Retire legacy Managed* /<br/>*Interaction / Unsafe<br/>audit all sites"]
    p0 --> p1 --> p2 --> p3 --> p4 --> p5 --> p6
    classDef landed fill:#d5e8d4,stroke:#82b366
    classDef planned fill:#fff2cc,stroke:#d6b656
    classDef security fill:#f8cecc,stroke:#b85450
    classDef cleanup fill:#f5f5f5,stroke:#999999
    class p0 landed
    class p1,p2 planned
    class p3,p4,p5 security
    class p6 cleanup
```

</details>

## 5. `ObjectResolution` — resolution flow with visibility enforcement

![ObjectResolution flow](diagrams/resolution.svg)

The landed `ObjectResolution` (CAUSEWAY-4086): every GraphQL call site now delegates to it -
`CommonMetaFetcher.visibleNavigableParent` / `.managedObject()`, and both `asPojo` implementations
(`ObjectFeatureUtils.asPojo`, `SimpleAction.asPojo`), the latter deduped into the hull in Phase 0.
`resolveManagedObject` composes bookmark lookup → adapt → USER-only visibility filter, so stale or
invisible objects resolve to an empty `Optional` — existence is not disclosed (CAUSEWAY-4050).

<details><summary>Mermaid source</summary>

```mermaid
flowchart TD
    c1["ObjectFeatureUtils.asPojo<br/>ref -> pojoIfCompatibleAndVisible<br/>id -> resolvePojo (type check)"]
    c2["CommonMetaFetcher<br/>.visibleNavigableParent<br/>(fail-closed breadcrumbs)"]
    c3["CommonMetaFetcher<br/>.managedObject()<br/>(metadata of hidden objects not disclosed)"]
    c4["SimpleAction.asPojo<br/>id -> resolvePojo<br/>visibility-only"]
    vis["ObjectResolution.isObjectVisible<br/>(ObjectManager, Object | ManagedObject,<br/>InteractionInitiatedBy)"]
    res["ObjectResolution.resolveManagedObject<br/>(BookmarkService, ObjectManager, Bookmark,<br/>InteractionInitiatedBy)"]
    lookup["BookmarkService.lookup(bookmark)<br/>-&gt; Optional&lt;Object&gt;<br/>(empty when stale)"]
    adapt["ObjectManager.adapt(pojo)<br/>-> ManagedObject"]
    mmvis["MmVisibilityUtils.isVisible<br/>USER: check consent / visibility<br/>FRAMEWORK / PASS_THROUGH: visible (by design)"]
    out1["boolean visible"]
    out2["Optional&lt;ManagedObject&gt;<br/>empty if stale OR invisible —<br/>existence not disclosed (CAUSEWAY-4050)"]
    c1 --> vis
    c2 --> vis
    c3 --> res
    c4 -->|"deduped (done)"| res
    res -->|"1. lookup"| lookup
    lookup -->|"2. adapt"| adapt
    adapt -->|"3. visibility filter (USER only)"| vis
    vis --> mmvis
    mmvis --> out1
    vis -.->|"as filter inside resolveManagedObject"| out2
    classDef landed fill:#d5e8d4,stroke:#82b366
    classDef planned fill:#fff2cc,stroke:#d6b656
    classDef meta fill:#dae8fc,stroke:#6c8ebf
    classDef hull fill:#ffffff,stroke:#82b366
    class c1,c2,c3,c4,out1,out2 landed
    class lookup,adapt,mmvis meta
    class vis,res hull
```

</details>