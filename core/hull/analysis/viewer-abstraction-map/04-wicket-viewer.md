# 04 - Wicket Viewer

**Modules.** `viewers/wicket/model` (UiObjectWkt, property/action/collection models, interaction delegates),
`viewers/wicket/ui` (components, pages), `viewers/wicket/viewer` (integration, services).
`model` depends on `viewer-commons-applib` + `viewer-commons-model`; `ui` on `viewer-commons-services/model` + prism.

**Test gate.** `viewers/wicket/ui-test`: 24 test files, mostly unit/component-level (scalar converters,
observation, choice providers, hints, errors, page priming). No e2e tests here - but see the new
`viewers/wicket/e2e-test` module (phase 5a, CAUSEWAY-4086): the Wicket viewer's first in-process e2e suite
(6 tests: `ObjectResolution_IntegTest`, `MemberInteraction_IntegTest`), driving real `DomainObjectPage`s via
`WicketTester` over a booted Spring context (H2 + JPA + the wicket viewer module). Weakest gate of all clients -
this is why Wicket is last in the migration order and needs tests added before refactoring.

## 1. Object model: `UiObjectWkt`

`models/UiObjectWkt.java` (305 lines) is the per-object UI model. Factories: `ofPageParameters`,
`ofAdapter`, `ofAdapterForCollection`, `ofBookmark` (`:76-110`). Holds a `BookmarkedObjectWkt`
(`models/interaction/BookmarkedObjectWkt.java`) which lazily loads the `ManagedObject` from a bookmark via
`BookmarkedObjectHolder` - **no object-level visibility check** on load (see [S1]).

`UiObjectWkt` implements `HasUiParentObject`, exposes `getPropertyModel(...)` (`:205`), `streamPropertyBookmarks`
(`:248`), view/edit mode switching (`toEditingMode`/`toViewingMode`), and rendering hints.
`streamPropertyBookmarks` uses `MemberHandle.Unsafe.get(candidateAdapter, prop, InteractionInitiatedBy.PASS_THROUGH)`
(`:253`) - legitimate, since it only extracts bookmarks (no user-visible data).

`viewers/commons` `UiObject.isVisible()` (`object/UiObject.java:30-32`) provides
`MmVisibilityUtils.isVisible(getManagedObject(), USER)` - the object-level visibility primitive Wicket can adopt.

*Phase 5a refinement (verified empirically, `ObjectResolution_IntegTest`):* the object-level check does fire
in the Wicket viewer, but at page priming rather than at resolution: `DomainObjectPage.primeForRendering`
throws an `ObjectMember.AuthorizationException` (opaque message) when `UiObjectWkt.isVisible()` is vetoed, and
`DomainObjectPage.onNewRequestCycle` additionally refreshes the entity (CAUSEWAY-3944), which requires the
request to run within a transaction - as the production webapp arranges, and as the e2e harness now does too.
The resolution gap itself (S1) was closed by the **security addition landed after sign-off**:
`BookmarkedObjectWkt.managedObject()` now verifies via hull `ObjectResolution.isObjectVisible(mo, USER)` and
fails closed, so every consumer of the bookmarked-object model - not only DomainObjectPage priming - is
refused an invisible object; the page-priming check remains as defence in depth.

## 2. Property models

Chain: `PropertyModel` (implements `HasUiProperty`) -> `UiPropertyWkt` (implements `viewers/commons` `UiProperty`)
-> `PropertyInteractionWkt` -> legacy `PropertyInteraction`.

- `PropertyInteractionWkt.loadPropertyInteraction()` (`:120-126`):
  `PropertyInteraction.wrap(ManagedProperty.lookupProperty(getBookmarkedOwner(), memberId, where))`.
  `startPropertyNegotiation()` (`:113-118`) -> `propIa.startPropertyNegotiation()` -> `PropertyNegotiationModel`
  (memoized via `_Lazy`, cleared on `resetPropertyToDefault`).
- `PropertyModel.validate(proposedNewValue)` (`:77-81`): `getManagedProperty().checkValidity(...)` ->
  `InteractionVeto.getReasonAsString` or null.
- `PropertyModel.applyValueThenReturnOwner()`: `getPendingPropertyModel().submit()` (writes through the
  negotiation model, which internally uses `Unsafe.set(USER)` after an `isVisible` check -
  `ManagedProperty.java:123,137-139`).
- `UiPropertyWkt` bridges to the commons `UiProperty` abstraction: `getPendingPropertyModel()`,
  `getManagedProperty()`, `getMetaModel()` (the `OneToOneAssociation`).

## 3. Action models

Chain: `ActionModel` (implements commons `HasManagedAction`/`HasActionInteraction`) -> `ActionInteractionWkt`
-> legacy `ActionInteraction`.

- `ActionModel.executeActionAndReturnResult()` (`:235-239`):
  `delegate.actionInteraction().invokeWithRuleChecking(pendingArgs)`.
- `ActionModel.isVisible()/isEnabled()` (`:263-270`): `getVisibilityConsent(delegate.where())` /
  `getUsabilityConsent(delegate.where())` - consent checked through the interaction stack.
- `ActionInteractionWkt` (`models/interaction/act/`) memoizes the `ObjectAction` (`actionMemento`) and holds
  `Where`, associated property/parameter/collection models. `forEntity(...)` handles `CAUSEWAY-3648`
  composite-value-type mixins (optional `ObjectAction` resolved later via `getMetaModel()`).
- `UiParameterWkt` (`models/interaction/act/`) implements commons `UiParameter` for action parameters.

## 4. Collection models

`models/coll/`: `CollectionModel` (interface), `CollectionModelAbstract`, `CollectionModelStandalone`,
`CollectionModelParented`, `CollectionModelEmpty`, plus `DataRowWkt`/`DataRowToggleWkt`.

- Backed by `DataTableInteractive` - which lives in **`core/metamodel/.../tabular/`**, not in Wicket.
- `CollectionModelStandalone.forActionModel` (`:17-20`) builds it from
  `ManagedAction.of(bookmarkedObject.getObject(), actionModel.getAction(), Where.NOT_SPECIFIED)` + the packed
  collection adapter. So Wicket's tabular rendering goes through the legacy `Managed*` stack and core's tabular API.
- `CollectionContentsAsSummary` (`ui/components/collection/present/summary/`) uses
  `MemberHandle.Unsafe.get(mo, numberAssociation, InteractionInitiatedBy.USER)` (`:139`) - one of only two
  `MemberHandle` uses in all of Wicket.

## 5. `MemberHandle` footprint

Only two sites (verified by grep): `UiObjectWkt.java:253` (PASS_THROUGH, bookmark extraction) and
`CollectionContentsAsSummary.java:139` (USER). Everything else goes through the legacy `Managed*`/
`PropertyInteraction`/`ActionInteraction`/`ParameterNegotiationModel` stack.

## 6. Interaction context

- `InteractionInitiatedBy`: implicit `USER` inside the legacy stack (which hardcodes it); one explicit
  `PASS_THROUGH` (bookmark extraction).
- `Where`: carried per-model (e.g. `ActionInteractionWkt.where`, passed to consent checks). More explicit than
  GraphQL/WrapperFactory, less explicit than RO's `ResourceContext`.
- No single per-request context object; context is distributed across Wicket models and `HasMetaModelContext`
  injection (25+ `MetaModelContext`, 34+ `HasMetaModelContext` imports across model+ui).

## 7. Error handling

`InteractionVeto` -> UI feedback (growl via `JGrowlUtil`, inline prompts, `errors/` package).
`PropertyModel.validate` returns the veto reason as a String for Wicket form validation.
`ui/observation/` provides render/collection observation for telemetry.

## 8. What moves into the hull (concrete)

| Hull concern | Source here | Notes |
|----------------|-------------|-------|
| `InteractionContext` | per-model `where` + implicit USER | needs a per-request context; Wicket has none today |
| `ObjectResolution` | `BookmarkedObjectWkt`/`BookmarkedObjectHolder`; `DomainObjectPage.primeForRendering` | **done (5b + security addition):** `UiObject.isVisible()` routes through hull `ObjectResolution.isObjectVisible(mo, USER)`; and - after sign-off - the resolution chokepoint `BookmarkedObjectWkt.managedObject()` enforces the same check, closing S1 (see above) |
| `MemberAccess` | `PropertyInteractionWkt`/`UiPropertyWkt` + `ActionModel` consent | **partly done (5b):** `UiActionForm` consent (the `ActionModel.isVisible/isEnabled` source) + `ParentedCollectionPanel` route through hull `MemberAccess`; the `PropertyInteractionWkt`/negotiation-model path stays legacy for phase 6 |
| `ActionInvocation` | `ActionModel.executeActionAndReturnResult` | **not adopted (5b decision):** Wicket uses `ManagedAction.invokeWithRuleChecking` + `route()` (`RoutingService` adaptation) - richer than the hull pipeline; replacing it would not be behavior-preserving, as in RO phase 4 |
| `InteractionErrors` | `errors/` + veto->UI mapping | adapter maps vetoes to Wicket feedback |

Gates: `viewers/wicket/ui-test` (unit/component) + `viewers/wicket/e2e-test` (phase 5a, landed: the
e2e/observation tests that were the refactoring precondition);
the lack of e2e is the main risk for this client.