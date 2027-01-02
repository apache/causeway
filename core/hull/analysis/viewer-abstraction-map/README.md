# Viewer Abstraction Map: Causeway v4 Metamodel Client Analysis

**Purpose.** Planning groundwork for the shared abstraction layer - the **hull** (`core/hull`,
artifact `causeway-core-hull`) - that all viewers (Wicket, RestfulObjects, GraphQL) and `WrapperFactory`
delegate their heavy lifting to, instead of each touching `core/metamodel` directly. The name reflects
its role: a hull that protects the kernel proper (the metamodel and core services) from its clients -
no client should need to know consent/visibility rules, handle mechanics, or veto-to-error mapping.

**Scope.** The four metamodel clients:

| # | Client | Modules | Role |
|---|--------|---------|------|
| 1 | GraphQL Viewer | `viewers/graphql/{model,viewer}` | Schema-driven GraphQL API over the metamodel |
| 2 | RestfulObjects Viewer | `viewers/restfulobjects/{rendering,viewer,applib,client}` | REST/Swagger API |
| 3 | Wicket Viewer | `viewers/wicket/{model,ui,viewer}` | Web UI |
| 4 | WrapperFactory | `core/runtimeservices/.../wrapper` + `api/applib/.../services/wrapper` | Programmatic proxy-based client (not a viewer, but a first-class hull client target) |

**Branch.** The analysis was generated on branch `4050-obj.vis.guard`, at the CAUSEWAY-4050 commit
("enforce object-level visibility"), which added object-level visibility enforcement to the GraphQL
viewer only (see [Security findings](#security-findings)). The docs now live on branch `4086-kernel`,
seeded by the hull pilot `4aaeeacd7b4` ("CAUSEWAY-4086: pilot (hull)"): it created the `core/hull`
module and made the GraphQL viewer its first consumer. Line references below are as of the pilot commit.

**Method.** Static analysis of main-source code (grep + read), import-frequency stats, pom dependency graph,
and test inventory. No files were modified during the analysis itself.

## Documents

| File | Contents |
|------|----------|
| [01-shared-surface.md](01-shared-surface.md) | Matrix: every metamodel API the four clients use, who uses what, and how interaction context is propagated |
| [02-graphql-viewer.md](02-graphql-viewer.md) | GraphQL deep-dive: `RichMemberAccess`, interactors, schema generation, mutations, error mapping, tests |
| [03-restfulobjects-viewer.md](03-restfulobjects-viewer.md) | RO deep-dive: `ResourceContext`, repr renderers, `Managed*` usage, action invocation, swagger, tests |
| [04-wicket-viewer.md](04-wicket-viewer.md) | Wicket deep-dive: `UiObjectWkt`, property/action/collection models, negotiation stack, tests |
| [05-wrapperfactory.md](05-wrapperfactory.md) | WrapperFactory deep-dive: proxy dispatch, event model, `SyncControl`, command replay, tests |
| [06-duplication-map.md](06-duplication-map.md) | Cross-client duplication: 10 clusters with concrete file pairs |
| [07-proposal.md](07-proposal.md) | Hull placement (decided, landed), API sketch (landed `ObjectResolution` + `MemberAccess` + `ActionInvocationPipeline`; `ObjectFacade` considered and dropped), migration plan with test gates |
| [08-diagrams.md](08-diagrams.md) | Visual summaries: architecture, visibility-enforcement status, duplication clusters, migration roadmap, resolution flow (SVG + Mermaid) |
| [09-unsafe-audit.md](09-unsafe-audit.md) | Phase-6 audit: every `MemberHandle.Unsafe` callsite in the reactor, classified (fused / gated-elsewhere / pass-through / framework / legacy-stack / extension), with the safety reasoning and residual risks |

## Key findings (summary)

1. **Three generations of access API coexist.** The metamodel offers (a) the new checked handle API
   (`PropertyHandle`/`CollectionHandle`/`ActionHandle` + `Capability`, in `core/metamodel/.../spec/feature/MemberHandle.java`),
   (b) the legacy `interactions/managed` stack (`ManagedProperty`/`ManagedCollection`/`ManagedAction`/`ActionInteraction`/
   `ParameterNegotiationModel`), and (c) `MemberHandle.Unsafe` (consent-bypassing statics). Each client mixes them differently:
   - **GraphQL**: checked handles almost exclusively (the only client that does); legacy stack only in
     `ApplicationEntryService` (domain-service actions) and `RichCollectionWindow` (data tables).
   - **RO**: legacy `Managed*` + `*Interaction` stacks for invocation/link-following; `MemberHandle.Unsafe` for value reads
     in renderers; checked `PropertyHandle` only in `ObjectAdapterUpdateHelper` (writes).
   - **Wicket**: legacy `Managed*` + `PropertyInteraction`/`ActionInteraction`/`ParameterNegotiationModel` throughout its
     model layer; `MemberHandle.Unsafe` in only two places.
   - **WrapperFactory**: `MemberHandle.Unsafe` for all value get/set, plus direct `isVisible`/`isUsable`/`isArgumentSetValid`
     checks with an event bus; no handle API, no `Managed*` stack.

2. **The legacy `Managed*` stack hardcodes `InteractionInitiatedBy.USER` internally** (e.g. `ManagedProperty.java:123,137-139`,
   `ManagedCollection.java:86`, `ActionInteraction.java:113,144,155`, `ParameterNegotiationModel.java:192,226,230`).
   Any hull abstraction must preserve the "check-then-access" semantics exactly.

3. **Object-level visibility (CAUSEWAY-4050) is enforced inconsistently.** GraphQL's `RichMemberAccess` is the closest existing
   shape to the abstraction we want, but it hardcodes `USER` in ~40 places across 21 files (9 handle-construction
   sites, 3 of them in `RichMemberAccess` itself), and its two `asPojo` resolvers (`ObjectFeatureUtils.asPojo` +
   `SimpleAction.asPojo`) duplicated the bookmark-to-pojo + visibility logic that RO/W/WF each implement
   differently - **the two GraphQL ones are now deduped into hull `ObjectResolution` (CAUSEWAY-4086, phase 0)**.
   Since CAUSEWAY-4086 the visibility check is centralized in hull `ObjectResolution`, and GraphQL delegates to it;
   RO/W/WF adoption is the security fix.

4. **`viewers/commons` already contains seed abstractions**: `UiObject.isVisible()` (object-level visibility;
   default impl at `UiObject.java:30-32` - the shape the hull's `ObjectResolution` now generalizes), plus the
   UI-layer `UiProperty`/`UiParameter`/`UiAttribute`/`UiString`/`UiActionForm`/`UiComponentFactory`, which stay put.
   These are UI-level and sit *above* the hull; the hull is below them.

5. **WrapperFactory is the hidden fourth client.** It already does resolve -> check consents -> access -> map veto to
   exception, programmatically, with an event bus and command recording on top. Its `SyncControl.isSkipRules` is
   exactly the `FRAMEWORK`-vs-`USER` decision the hull's `InteractionContext` must model explicitly.

## Security findings

### S1. Object-level visibility is not enforced on every client's resolution path
`CAUSEWAY-4050` added `MmVisibilityUtils.isVisible(mo, USER)` filtering to GraphQL's `asPojo` resolvers.
The other three clients resolve objects (`ResourceAbstract.objectAdapterFor`, `BookmarkedObjectWkt`,
`DomainObjectInvocationHandler.invoke`) **without** this check, so an invisible (removed/transient/hidden) object
is still reachable via a direct bookmark/id in RO, Wicket and WrapperFactory. The fix pattern is now proven in
GraphQL: resolve -> `MmVisibilityUtils.isVisible(mo, USER)` -> empty-or-continue; an invisible object is
indistinguishable from a nonexisting one. The hull's `ObjectResolution` (landed in `core/hull`, CAUSEWAY-4086)
centralizes this check, and GraphQL already delegates to it; RO/W/WF adoption is a security fix, not a refactor -
adopt per client with sign-off.

*Wicket refinement (phase 5a, verified empirically):* Wicket's page lifecycle checks object-level visibility:
`DomainObjectPage.primeForRendering` checks `UiObjectWkt.isVisible()` and throws an
`ObjectMember.AuthorizationException` - an opaque message, so a hidden instance is not rendered.  However the
object was still resolved (loaded from the store) first, and entry points using `BookmarkedObjectWkt` outside
the page lifecycle had no check at all.  **Security addition landed (after sign-off):** the check now runs at
the resolution chokepoint - `BookmarkedObjectWkt.managedObject()` verifies via hull
`ObjectResolution.isObjectVisible(mo, USER)` and fails closed - so every consumer of the bookmarked-object
model is refused an invisible object; the page-priming check remains as defence in depth.
`ObjectResolution_IntegTest` (the `viewers/wicket/e2e-test` module) pins both levels.

### S2. `MemberHandle.Unsafe` is a consent bypass used as a convenience
`MemberHandle.Unsafe.get/set` (and `getChoices`) skip visibility/usability checks. GraphQL main code never uses it
(verified), but RO renderers, Wicket models (2 sites) and WrapperFactory (all access) do. Every `Unsafe` call site
must be audited to confirm a preceding consent check covers it. The hull must not widen `Unsafe` usage.

**Audit done (phase 6, CAUSEWAY-4086):** see [09-unsafe-audit.md](09-unsafe-audit.md).  Every callsite in the
reactor is inventoried and classified.  **No confirmed exploitable gap:** each `USER`-initiated access is
either fused with a visibility check (the tabular `DataRow` pattern), preceded by a member-level consent
gate (the RO renderers via the phase-4 hull `MemberAccess`; the viewer-commons edit contexts), or is part of
the legacy stack whose owning negotiation model performs the check.  The residual risk is the S4 fragile
pattern (consent check and access in separate places), whose eventual fix is the hull `MemberAccess`
checked `read()`/`write()`/`choices()` operations - deliberately deferred to later phases.

### S3. `Where` is hardcoded or ignored in three of four clients
GraphQL hardcodes `Where.ANYWHERE` everywhere; WrapperFactory hardcodes it with a REVIEW comment; Wicket carries
it per-model but never derives it from the request. Only RO threads it properly (`ResourceContext.where()` from
`ResourceDescriptor`). The hull's `InteractionContext` should make `Where` explicit.

### S4. Legacy stack + `Unsafe` pair consent checks with access in two separate statements
RO's `ObjectPropertyReprRenderer` checks `usability()` then calls `Unsafe.get`; Wicket's negotiation model checks
`isVisible` then calls `Unsafe.set`. These are correct today but fragile: any refactor that separates the consent
stack from the access path silently drops enforcement. The hull's `MemberAccess` should fuse check+access into one
operation so they cannot drift apart.

## Where we are: the hull pilot (CAUSEWAY-4086)

The abstraction layer now exists as the **hull**: module `core/hull` (artifact `causeway-core-hull`,
module `org.apache.causeway.core.hull`), under the `core/` aggregator, depending only on
`causeway-applib` + `causeway-core-metamodel`. Its first class is `ObjectResolution`
(object-level visibility + bookmark resolution, CAUSEWAY-4050 semantics). The GraphQL viewer is the
first consumer: its object-visibility checks and meta resolution now delegate to the hull
(`ObjectResolution.isObjectVisible`, `CommonMetaFetcher.visibleNavigableParent`,
`CommonMetaFetcher.managedObject()`), and its two `asPojo` resolvers are deduped into
`ObjectResolution.pojoIfCompatibleAndVisible`/`resolvePojo` (phase 0 done).

The former long-term vision - an `ObjectFacade` service returning a handle on the domain object that
hides visibility/consent, bookmark resolution and staleness, member access, action invocation and
veto-to-error mapping - was considered and dropped (CAUSEWAY-4086): a survey of all four hull-consuming
clients found no rich fit (each tailors access per operation type), and the atomic hull operations
(`ObjectResolution`, `MemberAccess`, `ActionInvocationPipeline`) are already well-adopted directly;
see [07-proposal.md](07-proposal.md) section 2.

Phase 0 is **done** (CAUSEWAY-4086): GraphQL's two `asPojo` resolvers (`ObjectFeatureUtils.asPojo` +
`SimpleAction.asPojo`) are deduped into hull `ObjectResolution` (`pojoIfCompatibleAndVisible` +
`resolvePojo`), and `ObjectVisibility_IntegTest` is wired as the acceptance test (6/6 green).
Phases 1-4 are **done** (CAUSEWAY-4086; details in [07-proposal.md](07-proposal.md)): hull
`MemberAccessContext`/`MemberAccess`/`ActionInvocationPipeline`/`InteractionError` landed; GraphQL,
WrapperFactory and RO delegate their consent checks to the hull; object-level visibility was added to the
RO and WrapperFactory paths after sign-off.

Phase 5a is **done** (CAUSEWAY-4086): the new `viewers/wicket/e2e-test` module gives the Wicket viewer its
first in-process end-to-end suite (6 tests, green): `ObjectResolution_IntegTest` pins object resolution -
a visible archive renders; a hidden archive is refused with an opaque `AuthorizationException` (enforced at
page priming, see the S1 refinement above); a stale bookmark yields `ObjectNotFoundException`.
`MemberInteraction_IntegTest` pins member consent and interaction - hidden member values are not disclosed,
a visible property edits inline end-to-end, and a parameterless action executes and persists.
The harness (`WicketApplication_forTesting`, `DomainObjectPageTester`) is ported from the
`regressiontests` Wicket harness, generalized, and each request runs in an anonymous interaction within a
transaction, as a production Wicket request does. Phase 5b is **done** (CAUSEWAY-4086): the Wicket viewer consent checks route through the hull -
`UiActionForm` consent (the `ActionModel.isVisible/isEnabled` source) and `ParentedCollectionPanel`
via `MemberAccess`; `UiObject.isVisible()` via the new hull overload
`ObjectResolution.isObjectVisible(mo, USER)`; `ActionInvocation` not adopted (Wicket invocation is
richer - `invokeWithRuleChecking` + `RoutingService` adaptation - as in RO phase 4); the
`ParameterNegotiationModel` path stays legacy for phase 6.  Gates green: `viewers/wicket/e2e-test`
(6) + `viewers/wicket/ui-test` (101) + `viewers/graphql/test`+`test2` (160).

---
*Generated 2026-12-20 on branch `4050-obj.vis.guard`; updated 2026-12-21 for the hull pilot
(CAUSEWAY-4086, commit `4aaeeacd7b4`): the "kernel" concept became the **hull**, the module landed as
`core/hull`, and these docs moved into it; updated again 2026-12-21 for phase 0 (CAUSEWAY-4086):
GraphQL's two `asPojo` resolvers deduped into `ObjectResolution`, `ObjectVisibility_IntegTest` wired as
the acceptance test (6/6 green); updated 2026-12-23 for phase 5a (CAUSEWAY-4086): the
`viewers/wicket/e2e-test` module landed with the Wicket viewer's first e2e suite (6 tests, green), and the
S1 finding was refined with the empirically verified Wicket page-priming check; updated 2026-12-23 for
phase 5b (CAUSEWAY-4086): the Wicket viewer consent checks route through the hull (`UiActionForm`,
`ParentedCollectionPanel`, `UiObject.isVisible`), gates green.*
