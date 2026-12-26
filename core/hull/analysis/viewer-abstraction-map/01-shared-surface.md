# 01 - Shared Metamodel API Surface

Matrix of the metamodel APIs each client touches, with representative call sites (line references as of the hull
pilot, CAUSEWAY-4086; the analysis itself was generated on branch `4050-obj.vis.guard`).
APIs are grouped by the concern they serve; the duplication map ([06](06-duplication-map.md)) reuses these groups.

Legend: **G** = GraphQL viewer, **RO** = RestfulObjects viewer, **W** = Wicket viewer, **WF** = WrapperFactory.

## 1. Object resolution (id / bookmark / ref -> ManagedObject)

| Client | Mechanism | Call sites |
|--------|-----------|-----------|
| G | `BookmarkService.lookup` + `ObjectManager.adapt`, filtered by `ObjectResolution.isObjectVisible` (hull) | `ObjectFeatureUtils.asPojo` (rich + simple), `SimpleAction.asPojo` (action args) - **two near-duplicate implementations**, both patched by CAUSEWAY-4050; **deduped into hull `ObjectResolution` (CAUSEWAY-4086)** |
| RO | `Bookmark.forLogicalTypeNameAndIdentifier` -> `ObjectManager.loadObject` -> filter null/unspecified/empty -> else 404 | `ResourceAbstract.objectAdapterFor` (~:150-160) |
| W | `BookmarkedObjectWkt` / `BookmarkedObjectHolder` lazy-loads via bookmark | `UiObjectWkt.ofBookmark/ofPageParameters/ofAdapter` (`UiObjectWkt.java:76-110`) |
| WF | `ObjectManager.adapt(target)` on every intercepted invocation | `DomainObjectInvocationHandler.invoke` (~:110) |

Object-level visibility (`MmVisibilityUtils.isVisible(mo, USER)`): enforced in **G** and `viewers/commons`
`UiObject.isVisible()` (`UiObject.java:30-32`); **not enforced** in RO/W/WF resolution paths. Since CAUSEWAY-4086
the check is centralized in the hull's `ObjectResolution` and G delegates to it (`ObjectResolution.isObjectVisible`
in `SimpleAction.asPojo`; `pojoIfCompatibleAndVisible`/`resolvePojo` in `ObjectFeatureUtils.asPojo`;
`CommonMetaFetcher.visibleNavigableParent`/`managedObject()`); RO/W/WF adoption is the security fix.
See [S1](README.md#security-findings).

## 2. Member listing (spec -> properties / collections / actions)

| Client | Mechanism | Notes |
|--------|-----------|-------|
| G | `SpecificationLoader.snapshotSpecifications()` + `ObjectSpecification.stream*` via `TypeMapper`/`GraphQLTypeRegistry` | Schema generated once, dumped to `schema.gql` (verified by `VerifySchemaIntegTest`) |
| RO | `objectAdapter.objSpec().streamProperties(MixedIn.EXCLUDED)` etc. in `DomainObjectReprRenderer` | Mixed-in policy per render path |
| W | `UiObjectWkt.getPropertyModel` etc. + layout components | `HasMetaModelContext` injected 34x across model+ui |
| WF | `targetAdapter.objSpec().getMemberElseFail(resolvedMethod)`; mixin members via `MixedInMember` | `DomainObjectInvocationHandler.java:130,193-212` |

## 3. Property value read

| Client | API used | Call site |
|--------|----------|-----------|
| G | **Checked** `PropertyHandle.get` (via `RichMemberAccess.lookupVisibleSource`) | `RichAssociationGet`, `RichPropertyGetClobAbstract`, `RichPropertyGetBlob`, ... |
| RO | `MemberHandle.Unsafe.get(mo, member, initiatedBy)` | `ObjectPropertyReprRenderer.java:79`, `ObjectCollectionReprRenderer.java:91`, `DomainObjectReprRenderer` (link-follow) |
| W | Legacy `ManagedProperty` -> `PropertyNegotiationModel` (internally `Unsafe.get(USER)` after `isVisible` check) | `PropertyInteractionWkt.java:113-126`, `ManagedProperty.java:137-139` |
| WF | `MemberHandle.Unsafe.get(mo, prop, initiatedBy)` + `PropertyAccessEvent` | `DomainObjectInvocationHandler.java:273-277` |

## 4. Property choices / default / autocomplete

| Client | API used | Call site |
|--------|----------|-----------|
| G | `ActionHandle`/`PropertyHandle` defaults/choices via `RichMemberAccess` + `RichPropertyAutoComplete(Window)`, `RichPropertyChoices` | `domain/rich/query/Rich*.java` |
| RO | `MemberHandle.Unsafe.getChoices(mo, member, initiatedBy)` | `ObjectPropertyReprRenderer.java:165` |
| W | `ParameterNegotiationModel.getObservableParamChoices` (params) / choice providers | `select2/ChoiceProvider*` |
| WF | `Intent.DEFAULTS` / `Intent.CHOICES_OR_AUTOCOMPLETE` methods passed through to target | `DomainObjectInvocationHandler.java:137-138` |

## 5. Property write / validate

| Client | API used | Call site |
|--------|----------|-----------|
| G | **Checked** `PropertyHandle` (visibility -> `HiddenException`, usability -> `DisabledException`, then set) | `RichPropertySet.fetchData`, `SimpleMutationForProperty`, `SimplePropertyLobAbstract` |
| RO | **Checked** `new PropertyHandle(mo, prop, ctx.interactionInitiatedBy(), ctx.where())`; visibility veto silently skipped | `ObjectAdapterUpdateHelper.java:60` |
| W | Legacy `PropertyNegotiationModel.submit()` | `PropertyModel.applyValueThenReturnOwner`, `PropertyModel.validate` -> `checkValidity` (`PropertyModel.java:77-81`) |
| WF | `MemberHandle.Unsafe.set(mo, prop, initiatedBy, value)` after `isVisible`+`isUsable`+`isAssociationValid` checks + events | `DomainObjectInvocationHandler.java:285-312` |

## 6. Collection value read

| Client | API used | Call site |
|--------|----------|-----------|
| G | **Checked** `CollectionHandle` via `RichMemberAccess`; windows via `ManagedCollection.of(...).createDataTableModel()` | `RichCollectionGet`, `RichCollectionWindow.java:129` |
| RO | `MemberHandle.Unsafe.get` + `CollectionFacet.streamAdapters` | `ObjectCollectionReprRenderer.java:91-103` |
| W | `DataTableInteractive` (in `core/metamodel/.../tabular/`) built from `ManagedAction.of`/`ManagedCollection.of` | `CollectionModelStandalone.java:17-20`, `coll/CollectionModel*.java` |
| WF | `MemberHandle.Unsafe.get` + `wrapCollection`/`wrapMap` + `CollectionAccessEvent` | `DomainObjectInvocationHandler.java:315-370` |

## 7. Action parameter negotiation

| Client | API used | Call site |
|--------|----------|-----------|
| G | `ActionHandle` defaults/choices/autocomplete; mutations parse args then `validateAndSet`-style checks | `RichMutationForAction`, `SimpleMutationForAction`, `RichActionParams*` |
| RO | Legacy `ActionInteraction.startParameterNegotiation()` + manual parse/validate loop | `_DomainResourceHelper.invokeAction` (~:206-280) |
| W | Legacy `ActionInteractionWkt` + `ParameterNegotiationModel` (core-owned) | `ActionInteractionWkt.java`, `ActionModel.java` |
| WF | None (direct `objectAction.execute(head, args, initiatedBy)`) | `DomainObjectInvocationHandler.java:372-405` |

## 8. Action invocation

| Client | Pipeline | Call site |
|--------|----------|-----------|
| G | checked `ActionHandle` -> visibility/usability -> execute | `RichMutationForAction`, `SimpleAction`, `RichActionInvokeResult` |
| RO | `ActionInteraction.start` -> `checkVisibility` -> `checkUsability(intent)` -> `checkSemanticConstraint` -> negotiate -> parse -> validate params -> validate action -> (validateOnly?) -> `invokeWith` -> flush | `_DomainResourceHelper.invokeAction` |
| W | `ActionModel.executeActionAndReturnResult` -> `ActionInteractionWkt.actionInteraction().invokeWithRuleChecking(pendingArgs)` | `ActionModel.java:235-239` |
| WF | `runValidationTask{checkVisibility,checkUsability,checkValidity}` -> command listener -> `runExecutionTask{execute}` | `DomainObjectInvocationHandler.java:372-405` |

## 9. Consent primitives

All four clients ultimately call `ObjectMember.isVisible` / `isUsable` / `isAssociationValid` /
`ObjectAction.isArgumentSetValid(...)` with an `(ManagedObject, InteractionInitiatedBy, Where)` triple, and consume
`Consent` / `InteractionResult` / `InteractionVeto`.

| Client | Wrapper around the triple | Where it lives |
|--------|--------------------------|----------------|
| G | `RichMemberAccess.lookupVisibleSource` (handle-based, throws `HiddenException`) | `domain/rich/query/RichMemberAccess.java` |
| RO | `AbstractObjectMemberReprRenderer.usability()/visibility()` (`:302-308`) + `ObjectAdapterAccessHelper` | `rendering/domainobjects`, `viewer/resources` |
| W | `ActionModel.getVisibilityConsent/getUsabilityConsent(where)` + `PropertyModel.validate` | `models/ActionModel.java:263-270` |
| WF | `checkVisibility/checkUsability/checkValidity` + `notifyListenersAndVetoIfRequired` | `DomainObjectInvocationHandler.java:432-465` |

## 10. Interaction context propagation

| Client | `InteractionInitiatedBy` source | `Where` source |
|--------|--------------------------------|----------------|
| G | Hardcoded `USER` at each handle construction (42 uses); `FRAMEWORK` once (belt-and-braces, `ApplicationEntryService.java:191`) | Hardcoded `ANYWHERE` |
| RO | `ResourceContext.interactionInitiatedBy`, hardcoded `USER` at construction (`ResourceAbstract.resourceContext` ~:203) | `ResourceContext.where()` from `ResourceDescriptor` (:130-132) |
| W | Implicit `USER` inside legacy stack; `PASS_THROUGH` once (bookmark extraction, `UiObjectWkt.java:253`) | Per-model `where` field (e.g. `ActionInteractionWkt.where`) |
| WF | Derived: `syncControl.isSkipRules() ? FRAMEWORK : USER` (`:214-218`) | Hardcoded `ANYWHERE` (`:430`, REVIEW comment) |

## 11. Mixin handling

| Client | Mechanism |
|--------|-----------|
| G | Via `SpecificationLoader`/`TypeMapper` (mixin types appear as their own specs) |
| RO | `MixedIn.EXCLUDED`/`INCLUDED` filters when streaming members |
| W | `CAUSEWAY-3648` composite-value support in `ActionInteractionWkt.forEntity` (optional `ObjectAction`) |
| WF | `determineMixinMember` via `MixedInMember.hasMixinAction` (`:193-212`); `wrapMixin` in `WrapperFactoryDefault` |

## 12. Veto -> client error mapping

| Client | Mapping |
|--------|---------|
| G | `HiddenException` / `DisabledException` / `InvalidException` (+ window-specific) in `model/exceptions/` |
| RO | `InteractionFailureHandler.onFailure/onParameterListInvalid` -> `RestfulObjectsApplicationException` (HTTP status) + `exhandling/*` mappers |
| W | `InteractionVeto` -> UI feedback (growl/inline prompts); `PropertyModel.validate` returns reason string |
| WF | `ValidityEvent`->`InvalidException`, `VisibilityEvent`->`HiddenException`, `UsabilityEvent`->`DisabledException` (own classes in `api/applib/.../services/wrapper/`) |

Note: GraphQL and WrapperFactory each define their own `HiddenException`/`DisabledException`/`InvalidException` in
different packages with the same names - a duplication cluster ([D8](06-duplication-map.md)).
