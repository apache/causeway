# 06 - Cross-Client Duplication Map

Ten duplication clusters, each with the concrete implementations to reconcile. "Hull concern" names the
abstraction in [07-proposal.md](07-proposal.md) that would absorb it.

## D1. Object resolution by id / bookmark / ref  ->  hull `ObjectResolution`

**Status: GraphQL portion RESOLVED (CAUSEWAY-4086, phase 0)** - the two GraphQL `asPojo` implementations
were deduped into hull `ObjectResolution`; RO/W/WF still resolve independently (S1).

| Client | Implementation |
|--------|----------------|
| G | `ObjectFeatureUtils.asPojo` (rich/simple) - **RESOLVED:** ref branch delegates to hull `ObjectResolution.pojoIfCompatibleAndVisible`, id branch to `ObjectResolution.resolvePojo` |
| G | `SimpleAction.asPojo` (simple/query) - **was the near-duplicate of the above (CAUSEWAY-4050 had to patch both); RESOLVED:** delegates to the same hull methods (visibility-only `resolvePojo` overload, by design - no declared-type check on this path) |
| RO | `ResourceAbstract.objectAdapterFor` + `IResourceContext.objectAdapterForOidFromHref` |
| W | `BookmarkedObjectWkt` / `BookmarkedObjectHolder` (via `UiObjectWkt.ofBookmark`) |
| WF | `DomainObjectInvocationHandler.invoke` (`objectManager.adapt(target)`) |

Shared shape: id/bookmark/ref -> `BookmarkService`/`ObjectManager` -> filter -> not-found semantics.
The *missing* piece was object-level visibility (`MmVisibilityUtils.isVisible(mo, USER)`); G now delegates
the check to hull `ObjectResolution` (CAUSEWAY-4086), but RO/W/WF still lack it (S1). Unifying resolution
here also closes [S1].

## D2. Object-level visibility check  ->  hull `ObjectResolution` / `UiObject.isVisible`

- G: hull `ObjectResolution.isObjectVisible` (CAUSEWAY-4086) - called directly by `SimpleAction` (ref
filter) and `CommonMetaFetcher` (breadcrumbs/`managedObject()`); both `asPojo` resolvers apply it via
`ObjectResolution.pojoIfCompatibleAndVisible`/`resolvePojo` (D1 dedupe).
- commons: `UiObject.isVisible()` (`UiObject.java:30-32`).
- RO / W / WF: absent on resolution paths.

The check is one line but its *placement* is duplicated and incomplete. The hull now exposes it once
(`ObjectResolution`); every RO/W/WF resolver should call it.

## D3. Member consent (visibility / usability / validity)  ->  hull `MemberAccess`

| Client | Implementation |
|--------|----------------|
| G | `RichMemberAccess.lookupVisibleSource` x3 (handle-based, throws `HiddenException`) + manual consent in `RichPropertySet` |
| RO | `AbstractObjectMemberReprRenderer.usability()/visibility()` (`:302-308`) + `ObjectAdapterAccessHelper` |
| W | `ActionModel.getVisibilityConsent/getUsabilityConsent(where)` + `PropertyModel.validate` |
| WF | `checkVisibility/checkUsability/checkValidity` + `notifyListenersAndVetoIfRequired` |

All four wrap the same `(ManagedObject, InteractionInitiatedBy, Where)` -> `Consent`/`InteractionResult` triple,
each with its own veto-to-error conversion. This is the single biggest duplication cluster.

## D4. Property value read  ->  hull `MemberAccess.read`

- G: checked `PropertyHandle.get` (via `RichMemberAccess`).
- RO: `MemberHandle.Unsafe.get` (`ObjectPropertyReprRenderer:79`, `ObjectCollectionReprRenderer:91`).
- W: legacy `ManagedProperty` -> `PropertyNegotiationModel` (internally check-then-`Unsafe.get(USER)`).
- WF: `MemberHandle.Unsafe.get` + event.

Four different read paths for one operation. Note the legacy stack and RO both do **check-then-access**;
the hull read must preserve that pairing (or replace both steps with a checked handle where safe).

## D5. Property write / validate  ->  hull `MemberAccess.write`

- G: checked `PropertyHandle` + manual consent (`RichPropertySet`, `SimpleMutationForProperty`).
- RO: checked `PropertyHandle` (`ObjectAdapterUpdateHelper:60`), silent skip on invisible.
- W: legacy `PropertyNegotiationModel.submit()`.
- WF: `Unsafe.set` after explicit checks + command recording.

## D6. Action parameter negotiation  ->  hull `ActionInvocation.negotiate`

- RO: `ActionInteraction.startParameterNegotiation()` + manual parse/validate loop (`_DomainResourceHelper`).
- W: `ActionInteractionWkt` + `ParameterNegotiationModel` (core-owned).
- G: `ActionHandle` defaults/choices/autocomplete + `RichActionParams*`.
- WF: none (direct execute).

The legacy `ParameterNegotiationModel` (with its observable validation, `:135-233`) is shared by RO and W but
hardcodes USER internally. GraphQL reimplements the same negotiation on top of `ActionHandle`.

## D7. Action invocation pipeline  ->  hull `ActionInvocation.execute`

| Client | Pipeline |
|--------|----------|
| G | checked `ActionHandle` -> visibility/usability -> execute (`RichMutationForAction`) |
| RO | `ActionInteraction.start` -> checkVisibility -> checkUsability -> checkSemanticConstraint -> negotiate -> parse -> validate params -> validate action -> validateOnly? -> invokeWith -> flush |
| W | `ActionModel.executeActionAndReturnResult` -> `invokeWithRuleChecking(pendingArgs)` |
| WF | runValidationTask{check x3} -> command listener -> runExecutionTask{execute} |

RO's pipeline is the most complete (semantic constraints, validate-only, transaction flush). The hull pipeline
should be the union, with client-specific hooks (RO transaction flush, WF events/commands, G error mapping).

## D8. Veto -> error mapping  ->  hull `InteractionErrors`

- G: `model/exceptions/{HiddenException,DisabledException,InvalidException,Invalid*WindowException}`.
- WF: `api/applib/.../services/wrapper/{HiddenException,DisabledException,InvalidException}` - **same names,
  different package**.
- RO: `InteractionFailureHandler` -> `RestfulObjectsApplicationException` + `exhandling/*`.
- W: `InteractionVeto` -> UI feedback (growl / inline prompt / validate-returns-string).

A hull sealed hierarchy (`Hidden`/`Disabled`/`Invalid`/`NotFound`, carrying the `InteractionVeto` reason) with
per-client adapters removes the name clash and the mapping duplication.

## D9. Interaction context (initiatedBy + where) propagation  ->  hull `InteractionContext`

- G: hardcoded `USER`/`ANYWHERE` (~40 `USER` references across 21 files); no context object.
- RO: `ResourceContext` record carries both (the best existing shape) but hardcodes USER at construction.
- W: distributed across models; `where` per-model, USER implicit.
- WF: derived from `SyncControl.isSkipRules`; `Where` hardcoded `ANYWHERE` (REVIEW comment).

A single `record InteractionContext(InteractionInitiatedBy, Where, AccessIntent)` threaded through the hull
replaces all four. RO's `ResourceContext` can wrap/extend it.

## D10. Mixin member resolution  ->  hull `MemberListing` / `MemberAccess`

- WF: `determineMixinMember` via `MixedInMember.hasMixinAction` (`DomainObjectInvocationHandler:193-212`).
- RO: `MixedIn.EXCLUDED`/`INCLUDED` filters when streaming members.
- W: `CAUSEWAY-3648` composite-value optional `ObjectAction` in `ActionInteractionWkt.forEntity`.
- G: via `SpecificationLoader`/`TypeMapper`.

Mixin/mixed-in resolution is subtle and reimplemented four ways; the hull should own "resolve the effective
member for this target, honoring mixins".

---

## Strongest evidence of duplication

1. **GraphQL's two `asPojo` implementations** ([D1]) - the CAUSEWAY-4050 commit had to edit both in lockstep
   (`ObjectFeatureUtils.java` + `SimpleAction.java`), and still left RO/W/WF unpatched. **RESOLVED
   (CAUSEWAY-4086, phase 0):** both now delegate to hull `ObjectResolution`
   (`pojoIfCompatibleAndVisible` + `resolvePojo`); RO/W/WF unification remains (S1).
2. **Same-named exception classes in GraphQL and WrapperFactory** ([D8]) - two independent packages,
   `HiddenException`/`DisabledException`/`InvalidException`.
3. **Four consent-check wrappers over one triple** ([D3]) and **four property-read paths** ([D4]).
4. **The legacy `Managed*`/`ParameterNegotiationModel` stack** ([D6]) is shared by RO + W but bypassed by G
   (handles) and WF (direct) - three generations of API in active use simultaneously.