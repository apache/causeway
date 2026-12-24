/*
 *  Licensed to the Apache Software Foundation (ASF) under one
 *  or more contributor license agreements.  See the NOTICE file
 *  distributed with this work for additional information
 *  regarding copyright ownership.  The ASF licenses this file
 *  to you under the Apache License, Version 2.0 (the
 *  "License"); you may not use this file except in compliance
 *  with the License.  You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing,
 *  software distributed under the License is distributed on an
 *  "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 *  KIND, either express or implied.  See the License for the
 *  specific language governing permissions and limitations
 *  under the License.
 */

# 09 - MemberHandle.Unsafe Audit (CAUSEWAY-4086 phase 6)

**Purpose.**  Analysis finding S2 requires that every `MemberHandle.Unsafe` callsite be audited to
confirm a preceding consent check covers it, and that the hull never widens `Unsafe` usage.
This document is that audit: a complete inventory of the `MemberHandle.Unsafe` callsites across the
reactor, classified by initiator and context, with the safety reasoning for each class and the
residual risks.

**Method.**  Static analysis (`grep` over main sources, then read each callsite with its surrounding
gating).  No files were modified for the audit itself.

**Scope.**  All main-source `MemberHandle.Unsafe.{get,set,getDefault,getChoices,getAutoComplete,toDefault}`
callsites in `core`, `viewers`, `persistence`, `api`, `security`, `extensions`, `regressiontests`,
`testing`, `valuetypes`, `incubator`, `supplemental-model`.  The `MemberHandle` declaration itself is excluded.

## Classification

Each callsite is classified by its `InteractionInitiatedBy` and by where (if anywhere) the consent
check that must precede the access lives:

| Class | Meaning | Security posture |
|-------|---------|------------------|
| **C1 fused** | A visibility/usability check gates the access in the *same expression* | Safe by construction - check and access cannot drift apart |
| **C2 gated-elsewhere** | A member-level consent check precedes the access, but lives in another type / an earlier step | Safe today; the fragile S4 pattern - a refactor that separates the two silently drops enforcement |
| **C3 pass-through** | `PASS_THROUGH` initiator: bookmark extraction, serialization, view-model construction | Safe by contract - `PASS_THROUGH` is always authorized and discloses nothing user-facing |
| **C4 framework** | `FRAMEWORK` initiator, or the initiator is threaded from an interaction context | Safe by contract - `FRAMEWORK` is always authorized; the context carries the real initiator |
| **C5 legacy-stack** | The `Managed*` / `*NegotiationModel` / `*Interaction` internals themselves | The legacy stack; the consent check lives in the negotiation model / interaction that owns the access |
| **C6 extension** | An extension (eg Excel) reading/writing member values for export | Depends on the extension path gating; flagged where notable |

The load-bearing fact for C2-C5 is the metamodel contract: only `InteractionInitiatedBy.USER`
enforces visibility/consent (`MmVisibilityUtils.isVisible` short-circuits every other initiator to
visible).  So a `PASS_THROUGH`/`FRAMEWORK` access is *always* authorized by contract, and the audit
question only really bites for `USER`-initiated accesses.

## C1 - Fused check+access (safe by construction)

The visibility check gates the access in the same expression, so they cannot drift apart.  This is the
shape the hull wants everywhere; these are the reference pattern.

| Callsite | Initiator | Note |
|----------|-----------|------|
| `core/metamodel/.../tabular/simple/DataRow.java:51` | threaded | `property.isVisible(rowElement(), initiatedBy, ALL_TABLES).isAllowed() ? Unsafe.get(...) : empty` |
| `core/metamodel/.../tabular/simple/DataRow.java:56` | threaded | same, for collections |
| `core/metamodel/.../tabular/internal/DataRowInternal.java:75` | threaded | same pattern |
| `core/metamodel/.../tabular/internal/DataRowInternal.java:79` | threaded | same, for collections |

The `DataRow` variant additionally short-circuits `interactionInitiatedBy.isPassThrough() ||` before
the check, consistent with `MmVisibilityUtils` semantics.

## C2 - Gated elsewhere (safe today; the fragile S4 pattern)

A member-level consent check precedes the access, but lives in another type or an earlier step.
These are safe today because the gate is upstream; they are the S4 risk - a refactor that separates
the consent stack from the access path would silently drop enforcement.

### RO member renderers - gated by the hull (phase 4)

`DomainObjectReprRenderer.addProperties/addCollections/addActions` gate each member through hull
`MemberAccess(...).visibility()` and `continue` past vetoed members, so the member renderers below are
only invoked for visible members.  The access sites thread `getInteractionInitiatedBy()` from the
resource context.

| Callsite | Access | Gate |
|----------|--------|------|
| `viewers/restfulobjects/rendering/.../ObjectPropertyReprRenderer.java:79` | `get` (value) | `DomainObjectReprRenderer.addProperties` visibility gate |
| `viewers/restfulobjects/rendering/.../ObjectPropertyReprRenderer.java:165` | `getChoices` | same |
| `viewers/restfulobjects/rendering/.../ObjectCollectionReprRenderer.java:91` | `get` (value) | `DomainObjectReprRenderer.addCollections` visibility gate |
| `viewers/restfulobjects/rendering/.../ObjectActionReprRenderer.java:159` | `getChoices` (param) | `DomainObjectReprRenderer.addActions` visibility gate |

### Viewer commons - edit-form / prompt contexts - migrated (CAUSEWAY-4086, `b561837b77a`)

`getDefault`/`getChoices`/`getAutoComplete` are invoked from edit-form and prompt contexts, where the
member's visibility/usability was checked upstream (the panel/form is only rendered for a visible,
usable member).  These read defaults, choices and autocomplete values - they do not read the stored
value itself.  The S4 fragility (the gate living elsewhere) is closed: the check is now fused with
the access at each site.

| Callsite | Access | Now |
|----------|--------|-----|
| `viewers/commons/model/.../attrib/UiProperty.java` | `getDefault`, `getChoices`, `getAutoComplete` | hull checked operations (`defaultValue()`/`choices()`/`autoComplete()`) in the standard user context; `autoComplete()` defensive against the null-facet NPE |
| `viewers/commons/model/.../attrib/UiParameter.java` | `getDefault`, `getChoices`, `getAutoComplete` | fused: the visibility consent of the parameter (the same consent `whetherHidden()` uses) gates the access in the same expression |
| `viewers/commons/model/.../attrib/HasUiParameter.java` | `getDefault`, `getChoices`, `getAutoComplete` | same fusion (mirrors `UiParameter`) |

Parameter access needs the UI negotiation state (`ParameterNegotiationModel`), which the hull
`MemberAccess` does not model; a checked parameter facade (`ActionHandle`-based, pendingArgs via
`getParamValues()`) is a follow-up design item.

### Wicket collection summary - fixed (CAUSEWAY-4086, `19800f11531`)

| Callsite | Access | Note |
|----------|--------|------|
| `viewers/wicket/ui/.../collection/present/summary/CollectionContentsAsSummary.java` | `MemberHandle.Unsafe.get` (`USER`) - replaced by hull `MemberAccess.read()` | Was: read a numeric member to total a `BigDecimal` summary column, relying on the upstream collection being visible, without re-checking the numeric member's own visibility.  Now: each element member is read through the hull with a `(USER, Where.ALL_TABLES, ACCESS)` context - the same `Where` the data table uses for cell visibility (`DataRow.isVisible`) - so a hidden member reads as `InteractionOutcome.Denied` and is skipped rather than aggregated. |

The original reasoning - safe because summaries are a view feature offered only over already-visible
collections - covers the collection's visibility, but not the numeric member's own visibility: a member
the user may not see was folded into the sum/avg/min/max (CWE-200 family).  The user flagged this during
phase 6; the fix landed as an explicitly-approved security change, pinned by
`CollectionContentsAsSummary_IntegTest` (3 tests: the summary view is offered for an element type with a
BigDecimal member; a visible member aggregates; a member hidden in the table context discloses nothing).

**Residuals - both closed (CAUSEWAY-4086):**

1. ~~A member hidden on *every* element still renders an all-zero summary row~~ - closed in
   `1e502480c43`: the `Summary` counts the denied reads and exposes `isHiddenOnEveryElement()`; the
   panel skips the row in that case, so the member is not disclosed even as a zero row.  (An empty
   collection keeps the existing zero-row behaviour: no element to evaluate visibility against, and no
   values disclosed.)
2. ~~Element-level: hidden collection objects among the aggregated rows~~ - closed in
   `368f657f148`: `DataTableInternal` now filters its elements through
   `MmVisibilityUtils.filterOn(USER)` - the element-visibility filter the metamodel already applies to
   choices and autocomplete - once per table construction.  This restores the intent of ISIS-985
   (dropped in CAUSEWAY-2297 as "redundant, has major performance impact" - it was neither: nothing
   upstream filtered elements, and once per construction the cost is sustainable; dead-coded in
   CAUSEWAY-3772), and covers every consumer of the table layer: Wicket tables and summaries, GraphQL
   collection windows, action result tables.  Pinned by `DataTableVisibility_IntegTest` and a new case
   in `CollectionContentsAsSummary_IntegTest`.

## C3 - Pass-through (safe by contract)

`PASS_THROUGH` is always authorized and is used for bookmark extraction, serialization and
view-model construction - none of which discloses user-facing data that a consent check would govern.

| Callsite | Use |
|----------|-----|
| `viewers/wicket/model/.../models/UiObjectWkt.java:253` | bookmark extraction (`streamPropertyBookmarks`) |
| `core/metamodel/.../util/snapshot/XmlSnapshot.java:493,511,691,729,761` | XML serialization |
| `core/metamodel/.../object/MmSortUtils.java:57,58` | sorting |
| `core/metamodel/.../services/objectlifecycle/PropertyChangeRecord.java:166` | change tracking |
| `core/metamodel/.../facets/object/viewmodel/ViewModelFacetForDomainObjectAnnotation.java:124,141` | view-model construction |

## C4 - Framework-internal (safe by contract)

`FRAMEWORK` is always authorized, and the synthetic-action / navigation facets thread the real
initiator from the interaction context (`ic.initiatedBy()` / an `interactionInitiatedBy` parameter).

| Callsite | Initiator | Note |
|----------|-----------|------|
| `core/runtimeservices/.../command/CommandExecutorServiceDefault.java:267` | `FRAMEWORK` | command execution |
| `core/runtimeservices/.../wrapper/handlers/DomainObjectInvocationHandler.java:283,320,340` | context | WrapperFactory; phase 3 added the object-level visibility check on this path |
| `core/metamodel/.../spec/impl/OneToOneAssociationDefault.java:172` | param | framework plumbing |
| `core/metamodel/.../spec/impl/OneToManyAssociationDefault.java:121` | param | framework plumbing |
| `core/metamodel/.../facets/object/objectvalidprops/impl/ObjectValidPropertiesFacetImpl.java:53` | context | |
| `core/metamodel/.../facets/param/choices/ActionParameterChoicesFacetFromAction.java:80` | param | |
| `core/metamodel/.../postprocessors/param/ActionParameterChoicesFacetFromParentedCollection.java:53` | param | |
| `core/metamodel/.../facets/actions/synthetic/ParentedCollectionNavigationMatchingUtil.java:54,92` | param | |
| `core/metamodel/.../facets/actions/synthetic/DisabledFacetForNullScalarReferenceNavigation.java:57` | `ic.initiatedBy()` | |
| `core/metamodel/.../facets/actions/synthetic/DisabledFacetForEmptyParentedCollectionNavigation.java:58` | `ic.initiatedBy()` | |
| `core/metamodel/.../facets/actions/synthetic/ActionInvocationFacetForScalarReferenceNavigation.java:71` | param | |
| `core/metamodel/.../facets/object/projection/ProjectionFacetFromProjectingProperty.java:59` | `USER` | projection facet; internal to the projection machinery |
| `core/metamodel/.../objectmanager/ObjectCreatorFactory.java:79` | `FRAMEWORK` | `toDefault` on creation |

## C5 - Legacy-stack internals (phase-6 retirement targets)

These are the `Managed*` / `*NegotiationModel` / `*Interaction` internals themselves.  The consent
check lives in the negotiation model / interaction that owns the access (eg `PropertyNegotiationModel`
checks visibility/usability before `ManagedProperty` reads or writes).  They are the legacy stack the
hull is meant to absorb gradually.

| Callsite | Access |
|----------|--------|
| `core/metamodel/.../interactions/managed/ManagedProperty.java:136,152` | `set`, `get` (`USER`) |
| `core/metamodel/.../interactions/managed/ManagedCollection.java:86,98` | `get` (`USER`, param) |
| `core/metamodel/.../interactions/managed/PropertyNegotiationModel.java:70,84,91` | `getDefault`, `getAutoComplete`, `getChoices` |
| `core/metamodel/.../interactions/managed/ParameterNegotiationModel.java:312,442,448` | `getDefault`, `getAutoComplete`, `getChoices` |
| `core/metamodel/.../interactions/managed/ActionInteraction.java:127` | `get` (`USER`, composite value) |
| `core/metamodel/.../interactions/managed/ActionInteractionHead.java:58` | `getDefault` (`USER`) |

The legacy stack hardcodes `USER` internally (see README finding 2), so these accesses are
user-authorized by construction; the preceding check is what governs them.

### C5 phase 1 - fused checks (CAUSEWAY-4086, `4070c153f35`)

Phase 1 fuses the consent check with the access at the C5 sites whose values are display-side, or
whose own contract already promises enforcement - behavior-preserving in the gated flows,
tightening the ungated ones:

| Site | Phase 1 |
|------|---------|
| `PropertyNegotiationModel` - default / autoComplete / choices | **reverted** (`15d6a143670`): gating the default of a hidden mandatory property breaks its validity - see the scope correction below |
| `ParameterNegotiationModel` - autoComplete / choices | **fused**: a hidden parameter proposes no choices/autocomplete, via `getVisibilityConsent()` - the same consent `whetherHidden()` uses |
| `ManagedCollection.getCollectionValue()` / `streamElements()` | **fused**: honours the documented contract - a vetoed collection discloses no value and an empty Stream; only USER initiates enforce, FRAMEWORK/PASS_THROUGH keep the prior behavior |
| `ManagedProperty.reassessPropertyValue()` | already fused (C1 pattern) - no change needed |

**Scope correction (`15d6a143670`):** the `PropertyNegotiationModel` fusion was reverted after the
domainmodel regression suite caught a real side effect - gating the default of a hidden *mandatory*
property leaves `proposedValue` empty, so `submit()` commits empty and the mandatory veto fires (the
validation message gains a mandatory-reason suffix).  The default exists precisely to keep mandatory
properties valid, so the visibility check must not gate it; that site - and its choices/autocomplete
sibling, reverted together for coherence - needs more careful design.  The `ParameterNegotiationModel`
choices fusion and the `ManagedCollection` fusion are unaffected and remain.  The parameter-choices
behaviour is now pinned by the domainmodel regression test (`properMemberSupportDiscovery`): the
choices mechanism is still discovered (`hasChoices`), but a hidden parameter discloses no choices.

### C5 phase 2 - write-path gating (CAUSEWAY-4086)

Product decision: **a hidden property is not writable.**  `ManagedProperty.modifyProperty()`
now gates visibility (via `ManagedMember.checkVisibility()` - the same check the RO endpoints
apply at the interaction level) before validity, and only then performs the `Unsafe` set.
That closes the write path that `PropertyNegotiationModel.submit()` and other callers had left
ungated; the RO endpoints themselves are unaffected (they already gated at the interaction
level).  Pinned by `ManagedPropertyTest` (core/metamodel) and the regressiontest suites.

**Scope: visibility only, deliberately.**  The hull `MemberAccess.write()` also gates
usability, but that dimension is deliberately not gated here:

* the viewers already enforce usability (the RO endpoints check usability at the interaction
  level; Wicket only renders editable controls);
* gating usability broke regressiontests that encode deliberate behavior - the two
  `viewmodelWith*` domainmodel tests update a disabled property via `assertValueUpdate`, and
  the publishing 'Interaction Api (property update)' variant updates the deliberately
  `Editing.DISABLED` `name` property to prove that a property update publishes lifecycle
  events (the 'Wrapper Sync w/ Rules' variant needs that disabled property for its
  `DisabledException` expectation).

The hull `write()` usability gate is to be adopted when the legacy stack is retired in full;
`ManagedPropertyTest` pins the current scope, so adopting it later is a deliberate change.

### C5 phase 2b - composite-value binding (CAUSEWAY-4086)

`ActionInteraction.startAsBoundToProperty()` reads the property value to bind the composite-value
mixin actions (`CompositeValueUpdater` delegators, CAUSEWAY-3648).  It now checks the property's
member-level visibility (`ManagedProperty.checkVisibility()`) before the `Unsafe` read: a hidden
property discloses no value - the conventional lookup applies instead, yielding not-found for the
mixin memberId, consistent with the framework semantics that a member which does not exist, is
disabled or is not visible is reported as not-found.

The check is on the property, not the element type: value types have no type-level veto (always
visible), but the property whose element type is a value-type is a member of the owner and can be
hidden.  Pinned by `ActionInteractionTest` (core/metamodel): a hidden property reads no value and
resolves no mixin action; a visible property binds the mixin action to the value as before.
Note: the sibling `startAsBoundToParameter()` reads the parameter pending value (not a member
read); parameter visibility is governed by the parameter-negotiation fusion (phase 1 and
phase 2c below).

### C5 phase 2c - parameter defaults (CAUSEWAY-4086)

`ActionInteractionHead.defaults()` (the initial defaults sweep) and `ParameterNegotiationModel.reassessDefaults()`
(the cascading reset) read parameter defaults via `Unsafe.getDefault(..., USER)`.  After careful analysis these
are deliberately **not** gated on visibility:

* **The defaults keep mandatory members valid.**  Gating a hidden mandatory property/parameter default leaves it
  empty and fires the mandatory veto, which makes the action (or object) uncallable - the defaults exist
  precisely for this.  This was proven in phase 1, where gating a hidden mandatory property default broke its
  validity and the fusion was reverted (`15d6a143670`).
* **Not a disclosure surface.**  A hidden parameter is never rendered (the Wicket `AttributePanel` gates on
  `whetherHidden()`), and `PendingParamsSnapshot` is server-side state restoration - so a hidden parameter's
  pending value never reaches the client.  The default is server-side plumbing for the action invocation.
* **A principled asymmetry, consistent with phase 1.**  Disclosure facets (choices, autocomplete) are gated on
  visibility; value facets (the default, the pending value) are not.  Visibility governs disclosure, not the
  value plumbing the action requires.  Gating the defaults would change what hidden parameters submit on
  cascading resets, with no compensating benefit.

The decision is pinned by the domainmodel regression test (`properMemberSupportDiscovery`): hidden parameter 0
still receives its default ("my default-0") via `assertParameterValues`, which runs through
`ActionInteractionHead.defaults()` - so a future change that gated the defaults on visibility would fail that
test.  The rationale is also documented in comments at both callsites.  With this, the C5 deliberately-skipped
list is empty.

The parameter-choices fusion is pinned by the domainmodel regression test (`properMemberSupportDiscovery`
- a hidden parameter discloses no choices, though the mechanism is still discovered).  The e2e fixture
has no hidden collection nor a choices property.  The gates (mmtest 975, e2e 28, ui-test 101, graphql
134+26, RO 11, regressiontests suite 21 modules - 0 failures) evidence the behavior preservation; the
remaining fusions only close the ungated paths.

## C6 - Extension

| Callsite | Access | Note |
|----------|--------|------|
| `extensions/core/excel/applib/.../service/_CellMarshaller.java:63,98` | `get` (**`null`** initiator) | Excel export; passes `null` as `initiatedBy` - see the follow-up note below |
| `extensions/core/excel/applib/.../service/_ExcelConverter.java:458` | `set` (`PASS_THROUGH`) | Excel import |

## Conclusion

**No confirmed exploitable gap.**  Every `USER`-initiated `Unsafe` access is either fused with a
visibility check (C1), preceded by a member-level consent gate (C2), or is part of the legacy stack
whose owning negotiation model / interaction performs the check (C5).  The `PASS_THROUGH`/`FRAMEWORK`
sites (C3, C4) are always authorized by contract and disclose nothing a consent check would govern.

**Post-audit correction (CAUSEWAY-4086):** the C2 classification of the Wicket summary site rested on
the upstream collection gate; subsequent review established that the numeric member's own visibility
was not covered, and a hidden member's values did leak into the aggregates.  Fixed via hull
`MemberAccess.read()` (`19800f11531`); see the C2 section above.

**Residual risks / follow-ups:**

1. **The S4 fragile pattern (C2).**  The viewer-commons `getDefault/getChoices/getAutoComplete` sites
   and the Wicket summary site separate the consent check from the access.  The Wicket summary site has
   been migrated - it now reads through the hull `MemberAccess.read()`, and the hidden-member leak into
   its aggregates is closed (`19800f11531`; see the C2 section above) - and the hull `MemberAccess`
   checked operations (`read()`/`write()`/`choices()` plus `defaultValue()`/`autoComplete()`, the latter
   two covering the `getDefault`/`getAutoComplete` access these sites use; `autoComplete()` is defensive
   against the metamodel null-facet NPE) landed in phase 6 (CAUSEWAY-4086), pinned by
   `HullMemberAccess_IntegTest`.  All C2 sites have now been migrated: the Wicket summary
(`19800f11531`) and the viewer-commons sites (`b561837b77a` - UiProperty via the hull checked
operations; UiParameter/HasUiParameter via the fused parameter visibility consent; a checked
parameter facade is a follow-up design item).
2. **The Excel `_CellMarshaller` `null` initiator (C6).**  Passing `null` as `initiatedBy` to
   `Unsafe.get` is unusual; it is part of the export path and relies on upstream gating, but it merits
   a dedicated look (it is an extension concern, outside the four hull clients).
3. **Do not widen.**  The hull must not introduce new `Unsafe` usage; the C1 fused pattern and the
   hull `MemberAccess` consent checks are the sanctioned shapes.

**Relationship to the hull.**  The audit confirms the hull's direction: the C1 fused pattern is what
`MemberAccess` generalises, and the hull's checked `read()`/`write()`/`choices()` operations landed in
phase 6 (CAUSEWAY-4086).  The Wicket summary site was the first C2 site absorbed (`19800f11531`); the
remaining C2/C5 sites are what these operations and the legacy-stack retirement will absorb next - in
that order.
