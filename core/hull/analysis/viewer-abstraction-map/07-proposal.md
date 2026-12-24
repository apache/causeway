# 07 - Proposal: Shared Hull Abstraction Layer

## 1. Module placement (decided, landed)

**Decision: the module is `core/hull`** - artifactId `causeway-core-hull`, package
`org.apache.causeway.core.hull`, depending only on `causeway-applib` + `causeway-core-metamodel`. It is
registered in `core/pom.xml` and `bom/pom.xml`, and its pom description already states the intent: "Shared
layer of abstraction that all Causeway clients (the GraphQL, RestfulObjects and Wicket viewers, and the
WrapperFactory) delegate to." Landing it inside `core/` achieves the dependency goals the original
proposal had for a top-level `kernel/`:

- Viewers already depend on `core/*`, so adding a `core/hull` dependency is trivial.
- `WrapperFactory` lives in `core/runtimeservices`; the hull keeps
  `core/runtimeservices -> core/hull -> core/metamodel` acyclic.
- `viewers/commons` stays as-is: its `UiProperty`/`UiParameter`/menu/decorator abstractions are **UI-layer** and
  sit above the hull. Wicket already implements them (`UiPropertyWkt`, `ActionModel`); the hull does not
  replace them.

Historical note: the original recommendation was a top-level `kernel/`; `core/viewerkernel` was also
considered (works, but blurs the "all clients delegate here" intent). `core/hull` landed as the compromise -
inside `core/`, yet clearly named as the shared layer all clients delegate to.

## 2. Hull API sketch

Style per the causeway-metamodel skill: records, sealed interfaces, Apache license headers on every new file.
The hull wraps the existing public handle API (`PropertyHandle`/`CollectionHandle`/`ActionHandle` are public;
`MemberHandle.Capability`/`CapabilityRecord` stay package-private in `spec/feature` - the hull does not need
them). Dependency constraint: `causeway-applib` + `causeway-core-metamodel` only.

```java
// MemberAccessContext - LANDED (CAUSEWAY-4086), in core/hull.  The (initiatedBy, where, accessIntent) triple, threaded through everything:
public record MemberAccessContext(
        InteractionInitiatedBy initiatedBy,
        Where where,
        AccessIntent accessIntent) {
    // factories LANDED: forUser(), forFramework(), forPassThrough() - all default Where.ANYWHERE + AccessIntent.ACCESS
}

// ObjectResolution - LANDED (CAUSEWAY-4086), in core/hull. Actual shape (a @UtilityClass):
//   isObjectVisible(ObjectManager, Object|ManagedObject, InteractionInitiatedBy) - overloads
//   resolveManagedObject(BookmarkService, ObjectManager, Bookmark, InteractionInitiatedBy)
//       -> Optional<ManagedObject>  // empty if stale OR invisible: existence not disclosed
//   pojoIfCompatibleAndVisible(ObjectManager, ObjectSpecification, Object (nullable), InteractionInitiatedBy)
//       -> Optional<Object>  // shared resolution core: declared-type compatible AND visible, else empty
//   resolvePojo(BookmarkService, ObjectManager, Bookmark, [ObjectSpecification,] InteractionInitiatedBy)
//       -> Optional<Object>  // overloads: with declared-type check, and visibility-only (no type check)
// Only InteractionInitiatedBy.USER enforces visibility; FRAMEWORK/PASS_THROUGH skip it by design.

// ObjectFacade - first slice LANDED (CAUSEWAY-4086), in core/hull: the client-agnostic facade
// over a resolved domain object, composing the landed operations.  The earlier sketch (an interface
// returning Optional<T>) was a draft; the landed form is a record whose operations return the hull
// InteractionOutcome (denial-as-value, never a throw).  resolve() enforces object-level visibility
// (empty for stale/invisible - no existence disclosure); read()/write() delegate to MemberAccess,
// invoke() to ActionInvocationPipeline; a Denied maps to a client-agnostic InteractionError via
// InteractionError.from(member, denied).
public record ObjectFacade(ManagedObject managedObject) {
    static ObjectFacade of(ManagedObject managedObject);
    static Optional<ObjectFacade> resolve(BookmarkService, ObjectManager, Bookmark, MemberAccessContext);
    InteractionOutcome read(ObjectMember member, MemberAccessContext context);
    InteractionOutcome write(ObjectMember member, ManagedObject proposedValue, MemberAccessContext context);
    InteractionOutcome invoke(ObjectAction action, Can<ManagedObject> arguments, MemberAccessContext context);
}
// Pinned by ObjectFacade_forHullTest (read/write composition + veto->error mapping); invoke() and
// resolve() are pinned by the client e2e tests (they need a member executor / BookmarkService).

// MemberAccess - LANDED (CAUSEWAY-4086), in core/hull - checked, context-bound member access (replaces RichMemberAccess + consent wrappers)
public record MemberAccess(
        ManagedObject target, ObjectMember member, MemberAccessContext context) {
    Consent visibility();
    Consent usability();
    InteractionOutcome read();                    // checked get (veto -> Denied; visible -> Single/Empty, or Multiple for a collection)
    InteractionOutcome write(ManagedObject proposedValue);  // checked set (validity included)
    Can<ManagedObject> choices();
}

// InteractionOutcome - LANDED (CAUSEWAY-4086), in core/hull: the cardinality-aware result of a checked
// interaction (an action invocation, or a member read/write); non-generic.
public sealed interface InteractionOutcome {
    record Empty(ObjectSpecification objSpec)        implements InteractionOutcome {} // granted, no value
    record Single(ManagedObject element)             implements InteractionOutcome {} // granted, one value
    record Multiple(Can<ManagedObject> elements)     implements InteractionOutcome {} // granted, many values
    record Denied(InteractionVeto veto)              implements InteractionOutcome {} // vetoed (hidden/readonly/invalid)
}

// ActionInvocation - LANDED (CAUSEWAY-4086), in core/hull: negotiate -> validate -> execute pipeline.
// Actual shape (a @UtilityClass, static methods):
//   negotiate(ManagedObject target, ObjectAction action, MemberAccessContext context, Can<ManagedObject> arguments)
//       -> ActionInvocationNegotiation   // record: (action, actionOwner, context, arguments)
//   execute(ActionInvocationNegotiation) -> InteractionOutcome
//       // checks, in order: isVisible -> isUsable -> interactionHead -> isArgumentSetValid;
//       // first veto governs -> Denied(veto); else action.execute(head, arguments, initiatedBy)
//       // -> Single(result); a null result normalises to Empty(returnType)
// InteractionOutcome is the non-generic sealed interface from 'Outcome - decided design'
// below, generalised in phase 6 (Granted split into Empty/Single/Multiple by cardinality).

// InteractionError - LANDED (CAUSEWAY-4086 phase 3) in core/hull: sealed hierarchy; per-client adapters map to client error types
public sealed interface InteractionError permits Hidden, Disabled, Invalid, NotFound {
    InteractionVeto veto();
    record Hidden(ObjectMember member, InteractionVeto veto) implements InteractionError {};
    record Disabled(ObjectMember member, InteractionVeto veto) implements InteractionError {};
    record Invalid(ObjectMember member, InteractionVeto veto) implements InteractionError {};
    record NotFound(Identifier.Type type, String memberId) implements InteractionError {};
}

// MemberListing - visible members honoring mixins
public final class MemberListing {
    Stream<OneToOneAssociation> properties(ObjectSpecification spec, MemberAccessContext context);
    Stream<OneToManyAssociation> collections(ObjectSpecification spec, MemberAccessContext context);
    Stream<ObjectAction> actions(ObjectSpecification spec, MemberAccessContext context);
}
```

### Outcome - decided design (landed with phase 2)

`ActionInvocation.execute` (sketch above) returns `Outcome`. Revised after checking the
existing action pipeline: **the payload is always a `ManagedObject`, so `Outcome` is not
generic**. Evidence:

- `ObjectAction.execute(...)` already returns `ManagedObject`
  (`spec/feature/ObjectAction.java:115`).
- `ManagedAction.invoke(...)` already returns `Railway<InteractionVeto, ManagedObject>`
  (`ManagedAction.java:130`, `:142`) - the metamodel's own invocation result is
  veto-or-`ManagedObject`, an `Outcome` in all but name.
- `ManagedAction.route(...)` (`:162-180`) normalises every result into one
  `ManagedObject`: null/unspecified/empty -> `ManagedObject.empty(returnType)`; otherwise
  the `RoutingService`s may adapt the result pojo, falling back to the raw result.
- `ObjectManager.adapt(...)` (`:200-225`) shows the whole range fits one `ManagedObject`:
  null -> `empty`/`unspecified`, singular -> `adaptSingular`, plural ->
  `ManagedObject.packed(...)` over a `Can` of adapted elements. Value types, collections
  and even non-introspectable result types therefore need no separate `Outcome` case.
- `ActionInteraction.Result` (`ActionInteraction.java:56-60`) already carries the outcome
  as `ManagedObject actionReturnedObject` - singular, neither a `Can` nor generic.
- GraphQL agrees: `SimpleMutationForAction.fetchData` (`viewers/graphql/model`,
  `.../domain/simple/mutation/SimpleMutationForAction.java:189-190`) calls
  `objectAction.execute(...)` and unwraps `resultManagedObject.getPojo()`.

So the hull type is:

```java
// core/hull: result of a checked interaction (generalised in phase 6 from the phase-2 Outcome)
public sealed interface InteractionOutcome {
    record Empty(ObjectSpecification objSpec)    implements InteractionOutcome {}
    record Single(ManagedObject element)         implements InteractionOutcome {}
    record Multiple(Can<ManagedObject> elements) implements InteractionOutcome {}
    record Denied(InteractionVeto veto)          implements InteractionOutcome {}
}
```

"Granted, no result" (void action) is a `Granted` whose payload is
`ManagedObject.empty(returnType)`, per `route(...)`. If the hull ever needs raw pojo results
that resist adaptation, the generic can be reintroduced; nothing in today's pipeline asks
for it.

**Landed (CAUSEWAY-4086 phase 2)** as `ActionInvocationOutcome` - nested records
`Granted(ManagedObject payload)` / `Denied(InteractionVeto veto)`, non-generic, distinct from
`Railway` (see the Alignment bullet below); the pipeline itself is
`ActionInvocationPipeline.negotiate` / `ActionInvocationPipeline.execute`, per the updated
sketch in section 2.

**Generalised (CAUSEWAY-4086 phase 6)** to `InteractionOutcome`: `Granted` split by the
cardinality of the result into `Empty(ObjectSpecification)` / `Single(ManagedObject)` /
`Multiple(Can<ManagedObject>)`, and the type is reused for the hull `MemberAccess.read()` /
`write()` as well as action invocation.  `Denied(InteractionVeto)` is unchanged, and the
non-generic decision still holds (every payload is a `ManagedObject`, or a `Can` of them).

- **`InteractionVeto`** (`core/metamodel` `interactions/managed`) is already
  `record(VetoType, Consent)`, and its `VetoType` - `NOT_FOUND`, `HIDDEN`, `READONLY`,
  `INVALID`, `ACTION_NOT_SAFE`, `ACTION_NOT_IDEMPOTENT`, `ACTION_PARAM_INVALID` - is the
  pre-categorised denial reason, so viewers map it to their own error vocabulary instead of
  re-deriving it.
- **Alignment**: this is the `Outcome execute(Negotiation)` of the sketch above - the hull
  collects per-param and action vetoes during negotiation/execution, and `Denied` carries the
  governing veto. Note `ManagedAction.invoke` returns `Railway<InteractionVeto,
  ManagedObject>`; Phase 2 can either reuse `Railway` directly or alias it as `Outcome`.
  If both stay, the direction is settled: `Railway` may later be replaced by `Outcome` (the
  hull type can carry more - e.g. the `Granted` case gaining metadata), never the reverse.
- **Security caveat**: `NOT_FOUND` vs `HIDDEN` can disclose that an object exists. Viewers
  that must not disclose (GraphQL, RestfulObjects) collapse both to one opaque error at the
  edge - consistent with `ObjectResolution` resolving stale/invisible objects to an empty
  `Optional` (CAUSEWAY-4050). Note `InteractionVeto.notFound` already uses a single
  "does not exist, is disabled or is not visible" reason for exactly this reason.
- **Dependency note**: with a non-generic `Outcome` no new dependency is needed at all -
  `ManagedObject` and `InteractionVeto` both live in `core/metamodel`, which `core/hull`
  already declares. (The earlier `Can<T>`-in-`causeway-commons` concern is moot; if hull
  siblings still need `Can` - parameter lists, say - note that commons reaches `core/hull`
  only transitively today, `hull -> metamodel -> core/config` compile scope, and should
  then be declared explicitly in `core/hull/pom.xml`.)
- **Open points**: (a) a type-incompatible result - a separate `Outcome` case, or folded into
  `Denied(INVALID)`; (b) whether `Outcome` unifies with the `InteractionError` sketch above
  (permits `Hidden`, `Disabled`, `Invalid`, `NotFound`) or stays orthogonal - `Outcome` is the
  invocation result, `InteractionError` the per-member error vocabulary; (c) whether to reuse
  `Railway<InteractionVeto, ManagedObject>` directly instead of defining `Outcome` at all -
  if both coexist, `Railway` may later be replaced by `Outcome`, not the reverse.

## 3. What does NOT move into the hull

- **WrapperFactory-unique concerns**: the event bus (`InteractionListener` dispatch), command
  recording/replay (`CommandExecutorServiceDefault`), proxy generation (`ProxyGenerator`), async execution.
  These stay in `core/runtimeservices`; WrapperFactory delegates only resolution/consent/access/invocation.
- **UI-layer abstractions** in `viewers/commons` (`UiProperty`, `UiParameter`, menu, decorators, rendering hints).
- **`MemberHandle.Unsafe` itself** - it stays in `core/metamodel` for deliberate consent bypass
  (bookmark extraction, command replay). The hull does not remove it; it ensures each client pairs access with
  an explicit check, matching today's semantics.
- **The legacy `Managed*`/`ParameterNegotiationModel` stack** is not deleted up front. It is absorbed gradually
  (Phase 6) as the hull covers RO/W usage; Wicket's observable validation may need a hull equivalent first.

## 4. Migration plan (behavior-preserving, gated)

Seed from GraphQL (best gates), then WrapperFactory, then RO, then Wicket last (weakest gate).
Security fixes (object-level visibility in RO/W/WF) are **separate, explicitly approved changes**, not smuggled
into "behavior-preserving" phases.

| Phase | Work | Client touched | Gate (must stay green) |
|-------|------|----------------|------------------------|
| **0** | **Done (CAUSEWAY-4086):** `core/hull` module + `ObjectResolution` created; GraphQL migrated at `isObjectVisible`/`visibleNavigableParent`/`managedObject`; the two GraphQL `asPojo` implementations deduped into `ObjectResolution` (`pojoIfCompatibleAndVisible` + `resolvePojo`; D1 resolved for G); `ObjectVisibility_IntegTest` wired as acceptance test - 6/6 green. | GraphQL | `viewers/graphql/test` + `test2` (incl. `ObjectVisibility_IntegTest`, `VerifySchemaIntegTest`) |
| **1** | **Done (CAUSEWAY-4086):** hull `MemberAccessContext` + `MemberAccess` landed and GraphQL `RichMemberAccess` delegates to it (`6dabe8cb491`); `MemberAccessContext.forUser()` threaded through the remaining hardcoded `USER`/`ANYWHERE` callsites - simple + rich query/mutation resolvers, `ObjectFeatureUtils`/`CommonMetaFetcher`, and the viewer's `ResourceController` (`ApplicationEntryService` + `RichCollectionWindow` are documented exceptions). | GraphQL | same, esp. `SimpleVisibility`, `RichVisibility`, `DepartmentMutating`, `DeptHeadMutating` |
| **2** | **Done (CAUSEWAY-4086):** hull `ActionInvocationPipeline` landed (`negotiate` -> `execute`; `InteractionOutcome` = `Empty`/`Single`/`Multiple`/`Denied`, phase 2 as `Granted`/`Denied`); the four GraphQL action-invocation resolvers (`RichMutationForAction`, `SimpleMutationForAction`, `RichActionInvokeResult`, `SimpleAction`) delegate, denials mapped at the viewer edge via `InteractionOutcomeMapper`. | GraphQL | same - green: 160 tests, 0 failures, 1 pre-existing `@Disabled` skip |
| **3** | **Done (CAUSEWAY-4086):** WrapperFactory handler routes consent checks through hull `MemberAccessContext`/`MemberAccess` - `Where` explicit, the `:430` REVIEW removed (`23ce39f2495`); command-executor advisor policy delegates its framework checks to `MemberAccess` (`8b977675ec3`); hull `InteractionError` landed (`00ef69aac70`). Keep events/commands/proxying. **Security addition (landed after sign-off, `c618f97110a`):** object-level visibility is enforced in the WrapperFactory `invoke` path - `DomainObjectInvocationHandler.checkObjectVisibility` vetoes hidden entities fail-closed before any member handling (mixin visibility delegates to the mixee; `ObjectVisibilityEvent` wired into the dispatcher map); hidden instances now throw `HiddenException`, analogous to the RO viewer's 404. | WrapperFactory | green: runtimeservices 79 tests, `regressiontests/base` + `regressiontests/core-wrapperfactory` 9 tests (incl. 6 new `WrapperFactory_visibility_IntegTest`), `core/mmtest` 1072 - all 0 failures |
| **4** | **Done (CAUSEWAY-4086):** RO rendering module adopts hull `MemberAccess`/`MemberAccessContext` for its consent checks - hull dep landed (`7853db2878a`), the 7 consent callsites (`DomainObjectReprRenderer`, `AbstractObjectMemberReprRenderer`, `ContentNegotiationServiceOrgApacheCausewayV2`) route through `new MemberAccess(...).visibility()` with each site's own `(initiatedBy, where)` (`34615b185c6`). RO's action-invocation flow is **not** replaced (its per-param vetoes, semantic-constraint checks, validate-only mode, 422 mapping and `InteractionFailureHandler` are richer; the hull pipeline stays the template). **Security addition (landed after sign-off, `78467ad0e37`):** object-level visibility is enforced in the RO viewer's resolution path - `ResourceAbstract.getObjectAdapterElseThrowNotFound` filters via `ObjectResolution.isObjectVisible(..., USER)` (hull dep + `requires` added to the viewer module); hidden instances now return 404 NOT_FOUND, same as a stale bookmark (no disclosure); the `ObjectVisibility_IntegTest` hidden case flipped from the 200/empty-members pin to 404. | RO | green: `viewers/restfulobjects/test` 11 tests, 4 scenario classes (incl. `ObjectVisibility_IntegTest`) - 0 failures |
| **5** | **5a done (CAUSEWAY-4086):** the new `viewers/wicket/e2e-test` module landed - the Wicket viewer's first in-process e2e suite (6 tests, green): `ObjectResolution_IntegTest` pins object resolution (visible renders; hidden refused with an opaque `AuthorizationException` at page priming; stale bookmark yields `ObjectNotFoundException`), `MemberInteraction_IntegTest` pins member consent and interaction (hidden member values not disclosed; inline property edit end-to-end; parameterless action executes and persists); the harness is ported from the `regressiontests` Wicket harness, and each request runs in an anonymous interaction within a transaction. **5b done (CAUSEWAY-4086):** the Wicket viewer consent checks route through the hull - `UiActionForm.getVisibilityConsent/getUsabilityConsent` (viewers/commons; the consent source of `ActionModel.isVisible/isEnabled`; outside commons, consumed by Wicket only) via `MemberAccess` with each callsite own `(USER, Where, ACCESS)`, guards kept; `ParentedCollectionPanel` collection visibility via `MemberAccess`; `UiObject.isVisible()` - the object-visibility primitive behind `DomainObjectPage.primeForRendering` - via the new hull overload `ObjectResolution.isObjectVisible(mo, USER)`.  `ActionInvocation` is **not** adopted, as in RO phase 4: Wicket invocation is richer (`ManagedAction.invokeWithRuleChecking` = rule-checking execution + `route()` with `RoutingService` adaptation), so replacing it would not be behavior-preserving; the hull pipeline stays the template.  **Security addition (landed after sign-off):** resolution-level object visibility in `BookmarkedObjectWkt.managedObject()` via hull `ObjectResolution.isObjectVisible(mo, USER)` - S1 closed. | Wicket | `viewers/wicket/ui-test` (101 tests) + `viewers/wicket/e2e-test` (6 tests) |
| **6** | **Audit done (CAUSEWAY-4086):** every `MemberHandle.Unsafe` callsite inventoried and classified in [09-unsafe-audit.md](09-unsafe-audit.md) - no confirmed exploitable gap.  **Hull operations landed (CAUSEWAY-4086):** hull `MemberAccess` checked `read()`/`write()`/`choices()` landed, delegating to the metamodel checked handles (fusing the consent check with the access, the C1 pattern); `read()` and `write()` return an `InteractionOutcome` (`Empty`/`Single`/`Multiple`/`Denied`): a consent veto is a `Denied`, never a throw, and a member type the operation does not support throws `IllegalArgumentException`; pinned by `HullMemberAccess_IntegTest` (11 tests, green) and by the hull test harness (`MemberAccess_forHullTest`, 11 tests).  **Security addition (landed after sign-off, `19800f11531`):** the Wicket collection summary no longer folds hidden members into its aggregates - the `Summary` reads each element member through hull `MemberAccess.read()` with a `(USER, Where.ALL_TABLES, ACCESS)` context (the data table's cell-visibility context), so a hidden member reads as `Denied` and is skipped; pinned by `CollectionContentsAsSummary_IntegTest` (3 tests).  Residuals closed immediately after: the all-hidden-member row is now skipped (`1e502480c43`), and element-level hidden-object exclusion is restored in `DataTableInternal` via `MmVisibilityUtils.filterOn(USER)` (`368f657f148`) - covering Wicket tables and summaries, GraphQL collection windows and action result tables - pinned by `DataTableVisibility_IntegTest`.  **Legacy retirement: next** - with hull coverage in place, the C5 legacy-stack sites and the C2 fragile sites become the retirement targets, adopted incrementally per client (Wicket observable validation still needs a hull equivalent first). | all | `viewers/wicket/e2e-test` (hull ops + summary security pinned) + `core/mmtest` + client gates |

Each phase is one behavior-preserving commit series; the security additions (object-level visibility outside
GraphQL) are flagged separately and require explicit approval because they change observable behavior
(200-vs-404 / hidden-vs-visible).

## 5. Test gates summary

| Gate | Module | Files | Role |
|------|--------|-------|------|
| Metamodel regression | `core/mmtest` | ~209 | main gate for any `core/metamodel` change |
| GraphQL | `viewers/graphql/test`, `test2` | 36 + 5 (~28 e2e) | strongest client gate; seed |
| RO | `viewers/restfulobjects/test` | 4 scenario e2e (11 tests, incl. `ObjectVisibility_IntegTest`) | medium |
| Wicket | `viewers/wicket/ui-test`, `viewers/wicket/e2e-test` | 101 unit/component + 28 e2e (incl. the hull, summary-security and data-table-visibility pins) | medium - the e2e suite landed in phase 5a |
| WrapperFactory | `core/runtimeservices/src/test`, `regressiontests/core-wrapperfactory` | units + async e2e | good |

## 6. Risks

1. **Wicket had no e2e tests** - mitigated by phase 5a: the `viewers/wicket/e2e-test` module landed with the refactoring-precondition tests; phase 5b is now gated on that suite plus `viewers/wicket/ui-test`.
2. **Legacy stack hardcodes `USER`** (`ManagedProperty:123,137-139`, `ManagedCollection:86`,
   `ActionInteraction:113,144,155`, `ParameterNegotiationModel:192,226,230`). The hull must not change
   `initiatedBy` semantics in behavior-preserving phases; any change is a security-relevant edit.
3. **Check-then-access pairing** - RO renderers and the legacy stack separate the consent check from the
   `Unsafe` access. Replacing both with a checked handle is safe only where the check and access use the same
   `(initiatedBy, where)`; audit each site.
4. **Mixin subtleties** (D10) - `MixedInMember`, `CAUSEWAY-3648` composite values, and `MixedIn.EXCLUDED/INCLUDED`
   policies differ per client; `MemberListing` must be tested against each client's expectations.
5. **`viewers/webcomponents` is currently broken** (commented out of the root pom after the Spring Boot
   GraphQL upgrade) - out of scope, but note it as a future hull consumer.

## 7. Next step

Phase 0 is **done** (CAUSEWAY-4086): the hull and `ObjectResolution` landed; GraphQL delegates at
`isObjectVisible`/`visibleNavigableParent`/`managedObject`; the two GraphQL `asPojo` implementations
(`ObjectFeatureUtils.asPojo` + `SimpleAction.asPojo`) are deduped into `ObjectResolution`
(`pojoIfCompatibleAndVisible` + `resolvePojo`, removing the worst duplication - D1); and
`ObjectVisibility_IntegTest` is wired as the acceptance test (6/6 green on the `viewers/graphql/test`
+ `test2` gate).

Phase 1 is **done** (CAUSEWAY-4086): hull `MemberAccessContext` + `MemberAccess` landed
(`6dabe8cb491`) and GraphQL `RichMemberAccess` delegates to it; `MemberAccessContext.forUser()`
is now threaded through the remaining hardcoded `USER`/`ANYWHERE` callsites - the simple and rich
query/mutation resolvers, `ObjectFeatureUtils`/`CommonMetaFetcher`, and the viewer's
`ResourceController` (`ApplicationEntryService` and `RichCollectionWindow` are documented
exceptions).

Phase 2 is **done** (CAUSEWAY-4086): hull `ActionInvocationPipeline` landed - `negotiate(...)`
bundles the arguments into an `ActionInvocationNegotiation`, and `execute(...)` checks
`isVisible` -> `isUsable` -> `interactionHead` -> `isArgumentSetValid` in that order, returning
`InteractionOutcome.Single(element)` (void actions normalise to
`Empty(returnType)`, pojo `null`) or `Denied(veto)`.  The four GraphQL
action-invocation resolvers (`RichMutationForAction`, `SimpleMutationForAction`,
`RichActionInvokeResult`, `SimpleAction`) delegate to it, mapping denials at the viewer edge via
`InteractionOutcomeMapper` (`HIDDEN` -> `HiddenException`, `READONLY` -> `DisabledException`,
otherwise `IllegalArgumentException` carrying the veto's reason).  Behavior-preserving: same
check order, same exception types and feature identifiers as the pre-pipeline resolvers; the sole
divergence is the unreachable double-fault case (hidden/readonly *and* malformed arguments), where
old and new both reject without any state change.  Gate green: `viewers/graphql/test` (134 tests)
+ `test2` (26 tests, 1 pre-existing `@Disabled` skip) - 160 tests, 0 failures.

Phase 3 is **done** (CAUSEWAY-4086): hull `InteractionError`
landed (`00ef69aac70`); the WrapperFactory handler routes every consent check through hull
`MemberAccess`/`MemberAccessContext` (`23ce39f2495`) - the hard-coded `Where.ANYWHERE` field and
its REVIEW note are gone, `Where` is explicit in the access context, and the command-executor
advisor policy delegates its framework visibility/usability checks to `MemberAccess`
(`8b977675ec3`).  Behavior-preserving: `MemberAccess.forFramework()` is exactly the prior
`isVisible(target, FRAMEWORK, ANYWHERE)` call, and the handler keeps its event construction, veto
dispatch and `toException` mapping unchanged.  Two documented edges stay as-is:
`handleActionMethod` keeps its own invocation pipeline (the hull pipeline has no event/command
hooks yet), and the wrapper keeps `toException(InteractionEvent)` as its exception edge (the
applib `Hidden`/`Disabled`/`Invalid` exceptions each take an `InteractionEvent`, so
`InteractionError` is not mapped there yet - it lands complete in hull for future clients).
**Security addition landed** (after sign-off, `c618f97110a`): object-level visibility is enforced
in the WrapperFactory `invoke` path - `DomainObjectInvocationHandler` now runs
`checkObjectVisibility` before any member handling, so any interaction on a hidden entity
(including `title()`, `save()` and `origin()`) is rejected fail-closed with `HiddenException`; a
mixin is not a security boundary (the mixee's visibility is checked instead), the visible path is
unchanged, and `ObjectVisibilityEvent` - previously never dispatched - is wired into the
dispatcher map with a default `InteractionListener.objectVisible()`.
`WrapperFactory_visibility_IntegTest` pins all of this (6 tests: hidden entity rejected, visible
allowed, transient assertive, skipRules exempt, visible/hidden mixin).  Gate green:
runtimeservices 79 tests, `regressiontests/base` + `regressiontests/core-wrapperfactory` 9 tests
(incl. the 6 new visibility tests), `core/mmtest` 1072 tests - all 0 failures.

Phase 4 is **done** (CAUSEWAY-4086): the RO rendering
module now depends on `core/hull` (`7853db2878a`), and the 7 consent callsites route through
hull `MemberAccess`/`MemberAccessContext` (`34615b185c6`) - `DomainObjectReprRenderer`
(properties, collections, actions), `AbstractObjectMemberReprRenderer` and
`ContentNegotiationServiceOrgApacheCausewayV2` each build their context from their own
`getInteractionInitiatedBy()` and `resourceContext.where()` with `AccessIntent.ACCESS`, and
keep the `Consent.isAllowed()` predicate and `final Consent` locals, so the filtering
semantics are unchanged. **Action-flow decision:** RO's action invocation is **not** replaced
by the hull `ActionInvocationPipeline` - RO's flow is richer (per-parameter vetoes,
semantic-constraint checks, validate-only mode, 422 error mapping,
`InteractionFailureHandler`), so the hull pipeline remains the template for future clients and
phase 4 adopts the hull for consent checks only. **Security addition landed** (after sign-off,
`78467ad0e37`): object-level visibility is enforced in the RO viewer's object-resolution
path - `ResourceAbstract.getObjectAdapterElseThrowNotFound`, the chokepoint behind all 12
callsites in `DomainObjectResourceServerside`, now filters the loaded object through
`ObjectResolution.isObjectVisible(..., InteractionInitiatedBy.USER)` before NOT_FOUND; the
viewer module takes the hull dependency and `requires` (mirroring `7853db2878a`).
Behavior change: a hidden instance now answers 404 NOT_FOUND, exactly like a stale bookmark -
indistinguishable from a nonexisting object, so its existence is not disclosed (previously:
200 OK with the object shell and an empty `members` map). `ObjectVisibility_IntegTest`
(+ `Archive` fixture declaring `hidden()`, and `ArchiveRepository`) originally pinned the
200 behavior (`cb52356a8ef`); its hidden case now flips to pin the 404 (and asserts the
fixture's content is not leaked), while the visible case is unchanged. Gate green:
`viewers/restfulobjects/test` 11 tests (Department 4, Staff 4,
ObjectVisibility 2, HomePage 1) - 0 failures.

Phase 5a is **done** (CAUSEWAY-4086): the new `viewers/wicket/e2e-test` module
(artifact `causeway-viewer-wicket-e2e-test`) gives the Wicket viewer its first in-process end-to-end
suite, as the refactoring precondition demanded.  It boots the wicket viewer module over H2 + JPA
(`CausewayViewerWicketE2ETestManifest`, in the manner of the RO/GraphQL test modules), and drives real
`DomainObjectPage`s via `WicketTester` through a harness ported from the `regressiontests`
`Configuration_usingWicket` (`WicketApplication_forTesting`, `PageFactory_forTesting`,
`DomainObjectPageTester`), with each request wrapped in an anonymous interaction within a transaction
(`Abstract_IntegTest.run`/`call`, in the manner of `RegressionTestAbstract`).  Six tests, green:
`ObjectResolution_IntegTest` - a visible archive renders (title, label, content); a hidden archive is
refused with an opaque `ObjectMember.AuthorizationException`, enforced at page priming
(`DomainObjectPage.primeForRendering` checks `UiObjectWkt.isVisible()`) - which refines finding S1: the
object is still resolved (loaded) before the page refuses it, so the resolution-level check remains a
separate security addition; a stale bookmark yields `ObjectNotFoundException`.
`MemberInteraction_IntegTest` - a member hidden via annotation is not listed at all, a member hidden
imperatively is listed but its value is not disclosed; a visible property (`@Property(editing =
Editing.ENABLED)`; properties are readonly by default in v4) edits inline end-to-end and persists; a
parameterless action (`seal`) executes directly and persists.  Existing gates unaffected:
`viewers/wicket/ui-test` 101 tests, `viewers/wicket/viewer` 17 tests - all green.

Phase 5b is **done** (CAUSEWAY-4086): the Wicket viewer consent checks route through the hull,
behavior-preserving, gated on `viewers/wicket/e2e-test` (6 tests) + `viewers/wicket/ui-test`
(101 tests), both green.

- `viewers/commons/model` takes the hull dependency (pom + module-info, mirroring the restfulobjects
  rendering module), and `UiActionForm.getVisibilityConsent/getUsabilityConsent` - the consent source
  of `ActionModel.isVisible/isEnabled` and the other Wicket action UI - route through hull
  `MemberAccess`/`MemberAccessContext` with each callsite own `(USER, Where, ACCESS)`; the two guards
  of `getVisibilityConsent` (missing action owner; hidden owner type) are kept as-is.  Outside
  viewers/commons, `UiActionForm`/`HasManagedAction` is consumed by the Wicket viewer only.
- The wicket ui module takes the hull dependency, and `ParentedCollectionPanel` collection visibility
  (`collectionMetaModel.isVisible(objectAdapter, USER, Where.OBJECT_FORMS)`) routes through hull
  `MemberAccess`.
- Hull `ObjectResolution` gains an `isObjectVisible(ManagedObject, InteractionInitiatedBy)` overload
  (the check operates on the managed object alone), and `UiObject.isVisible()` - the object-level
  visibility primitive behind `DomainObjectPage.primeForRendering`, pinned by
  `ObjectResolution_IntegTest` - routes through it.
- `ActionInvocation` is **not** adopted for Wicket, as decided for RO in phase 4: Wicket invocation
  goes through `ManagedAction.invokeWithRuleChecking` (rule-checking execution) + `route()`
  (`RoutingService` adaptation), which is richer than the hull pipeline (plain `execute` +
  null-normalisation); replacing it would not be behavior-preserving.  The hull pipeline stays the
  template for future clients.
- **Security addition landed (after sign-off):** object-level visibility is enforced in the Wicket
  viewer resolution path - `BookmarkedObjectWkt.managedObject()` verifies via hull
  `ObjectResolution.isObjectVisible(mo, USER)` and fails closed with the same opaque
  `ObjectMember.AuthorizationException` the page lifecycle used to throw, so every consumer of the
  bookmarked-object model - not only `DomainObjectPage` priming - is refused an invisible object
  (finding S1, closed); `hidden_archive_is_not_resolvable` pins the resolution-level enforcement
  directly, the page-level tests pin the observable outcome; the page-priming check remains as
  defence in depth.  Mirrors the RO phase-4 and WrapperFactory phase-3 additions.
- Remaining legacy, for phase 6: `UiParameter.whetherHidden/disabledReason` and
  `PropertyModel.validate` still go through `ParameterNegotiationModel` (the legacy stack hardcodes
  `USER` internally).

Phase 6's audit is **done** (CAUSEWAY-4086): every `MemberHandle.Unsafe` callsite is inventoried and
classified in [09-unsafe-audit.md](09-unsafe-audit.md), with no confirmed exploitable gap.  The legacy
`Managed*`/`*Interaction`/`ParameterNegotiationModel` retirement is **not yet applicable**: the hull does
not yet cover the legacy stack's needs, so retiring it now would be a behavior change, not a
behavior-preserving refactor.  What unblocks it - and the S4 fragile-pattern sites - is the next piece of
hull work.

Phase 6's hull work is **done** (CAUSEWAY-4086): the hull `MemberAccess` checked `read()`/`write()`/`choices()`
operations landed, delegating to the metamodel checked handles (fusing the consent check with the access,
the C1 tabular pattern).  `read()` and `write()` return an `InteractionOutcome` (`Empty`/`Single`/`Multiple`/`Denied`): a consent veto
is a `Denied`, never a throw; `choices()` maps a veto to an empty `Can`; and a member type the operation
does not support throws `IllegalArgumentException` (an API misuse, distinct from a veto).
Pinned by `HullMemberAccess_IntegTest` (12 tests, green).  A later security addition:
`read()` on a collection excludes elements the initiator may not see (hidden, removed or
transient objects) via `MmVisibilityUtils.filterOn` - mirroring the data-table row filter - with
only USER-initiated contexts enforcing element visibility; and `DataTableInternal.forAction`
now yields an empty table for a null action result (the missing-return bug fixed).

The coverage prerequisite for that adoption is also **done** (CAUSEWAY-4086): `MemberAccess` gained
`defaultValue()` and `autoComplete()` - the `getDefault`/`getAutoComplete` access that the C2 and C5 sites
need - backed by a new checked `PropertyHandle.getDefault` in `core/metamodel` (mmtest 1072 green).
`autoComplete()` is defensive: a property without an autocomplete facet yields an empty `Can`, rather than
a null-facet NPE from the metamodel.

Next: retire the C5 legacy-stack sites (`ManagedProperty`/`ManagedCollection`/
`Property+ParameterNegotiationModel`/`ActionInteraction+Head`), incrementally per client; now that
hull coverage exists, this becomes a behavior-preserving, gated refactor.  C5 phase 1 (`4070c153f35`)
fused the consent check into the display-side legacy reads; the `PropertyNegotiationModel` default/choices
fusion was reverted (`15d6a143670`) - gating the default of a hidden mandatory property makes `submit()`
commit empty and fire the mandatory veto - leaving the parameter-choices and `ManagedCollection` fusions
in place; the write path (`modifyProperty`), the submitted-value default fills
(`reassessDefaults`/`ActionInteractionHead.defaults`) and the composite-value binding
(`startAsBoundToProperty`) need their own analysis (see the audit C5 section).  All C2 fragile sites have
been absorbed: the Wicket summary (`19800f11531`, closing the hidden-member leak in its aggregates)
and the viewer-commons sites (`b561837b77a` - UiProperty via the hull checked operations;
UiParameter/HasUiParameter via the fused parameter visibility consent; a checked parameter facade is
a follow-up design item).  Wicket observable validation still needs a hull equivalent before its
negotiation-model path can retire.  The
long-term destination remains `ObjectFacade` (section 2) - the facade-first shape that turns resolution
+ visibility + member access + action invocation into one client-agnostic entry point.

**Test-domain consolidation (step 2, `f0c2d223ade`; family merge completed `a9ad742f817`).**  The
viewer test domains are scattered - and partly duplicated - across the suites.  Curated them into a
shared `domain` package in `core/mmtestsupport`, starting with the cleanest candidate: the standalone
`Archive` domain (identical across the graphql and RO suites, independent of the diverged `Department`
family).  mmtestsupport hosts the canonical `Archive` (plus a `jakarta.persistence-api` dep for
JPA-entity sample domains).

The `Department` family - earlier deferred because graphql grew windowing/mutation instrumentation and
extra collections onto it, and RO carried a `SecondaryKey` - has now been **fully merged**.  Decision:
accept a deliberately unclean union of all viewer members rather than keep divergent copies; the few
genuinely viewer-specific hooks are retained but documented as such (e.g. the RO `Staff` photo
actions).  All three suites that carried a copy now delegate to the shared family; the per-viewer
`UniversityModule` component-scans and entity-scans the shared package via the shared `Archive`
marker, while the per-viewer `ArchiveRepository` stays local and imports the shared `Archive`:
`viewers/restfulobjects/test` (`e19118015b9`), `viewers/graphql/test` (`44a10b02f42`) and
`viewers/graphql/test2` (`a9ad742f817`, whose domain was a simpler variant, so convergence is additive
there).  wicket never carried this family.

One removal along the way: the RO `SecondaryKey` action-parameter type was dropped rather than shared -
Causeway binds a composite-value action parameter through a `ValueSemanticsProvider` that the type never
registered, so it could not bind on a fresh build (secondary-key support is a framework-level topic for
later).  The RO photo action now resolves the department by `String` name.

Gates after the merge: RO 10/10 (Department 4, Staff 3, ObjectVisibility 2, HomePage 1), graphql-test
and graphql-test2 green, mmtest 1072/1072, hull 11/11.