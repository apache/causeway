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

### Viewer commons - edit-form / prompt contexts

`getDefault`/`getChoices`/`getAutoComplete` are invoked from edit-form and prompt contexts, where the
member's visibility/usability was checked upstream (the panel/form is only rendered for a visible,
usable member).  These read defaults, choices and autocomplete values - they do not read the stored
value itself.

| Callsite | Access |
|----------|--------|
| `viewers/commons/model/.../attrib/UiProperty.java:83,88,93` | `getDefault`, `getChoices`, `getAutoComplete` |
| `viewers/commons/model/.../attrib/UiParameter.java:89,94,99` | `getDefault`, `getChoices`, `getAutoComplete` |
| `viewers/commons/model/.../attrib/HasUiParameter.java:83,88,93` | `getDefault`, `getChoices`, `getAutoComplete` |

### Wicket collection summary

| Callsite | Access | Note |
|----------|--------|------|
| `viewers/wicket/ui/.../collection/present/summary/CollectionContentsAsSummary.java:139` | `get` (`USER`) | Reads a numeric member to total a `BigDecimal` summary column; relies on the upstream collection being visible - the numeric member's own visibility is not re-checked here |

The Wicket summary site is the one C2 callsite worth watching: it reads a member value whose own
visibility is not re-checked at the callsite.  It is safe because summaries are a view feature offered
only over already-visible collections, but it is the pattern the hull's checked operations would fuse.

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
| `core/metamodel/.../interactions/managed/ManagedProperty.java:123,139` | `set`, `get` (`USER`) |
| `core/metamodel/.../interactions/managed/ManagedCollection.java:86,98` | `get` (`USER`, param) |
| `core/metamodel/.../interactions/managed/PropertyNegotiationModel.java:70,84,91` | `getDefault`, `getAutoComplete`, `getChoices` |
| `core/metamodel/.../interactions/managed/ParameterNegotiationModel.java:312,442,448` | `getDefault`, `getAutoComplete`, `getChoices` |
| `core/metamodel/.../interactions/managed/ActionInteraction.java:113` | `get` (`USER`, composite value) |
| `core/metamodel/.../interactions/managed/ActionInteractionHead.java:58` | `getDefault` (`USER`) |

The legacy stack hardcodes `USER` internally (see README finding 2), so these accesses are
user-authorized by construction; the preceding check is what governs them.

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

**Residual risks / follow-ups:**

1. **The S4 fragile pattern (C2).**  The viewer-commons `getDefault/getChoices/getAutoComplete` sites
   and the Wicket summary site separate the consent check from the access.  They are safe today because
   the gate is upstream, but the eventual fix is the hull `MemberAccess` checked operations - `read()`/`write()`/`choices()` plus
   `defaultValue()`/`autoComplete()` (the latter two covering the `getDefault`/`getAutoComplete` access
   these sites use; `autoComplete()` is defensive against the metamodel null-facet NPE) - landed in phase 6
   (CAUSEWAY-4086), pinned by `HullMemberAccess_IntegTest`; migrating these C2 sites onto them is the next step.
2. **The Excel `_CellMarshaller` `null` initiator (C6).**  Passing `null` as `initiatedBy` to
   `Unsafe.get` is unusual; it is part of the export path and relies on upstream gating, but it merits
   a dedicated look (it is an extension concern, outside the four hull clients).
3. **Do not widen.**  The hull must not introduce new `Unsafe` usage; the C1 fused pattern and the
   hull `MemberAccess` consent checks are the sanctioned shapes.

**Relationship to the hull.**  The audit confirms the hull's direction: the C1 fused pattern is what
`MemberAccess` generalises, and the hull's checked `read()`/`write()`/`choices()` operations landed in
phase 6 (CAUSEWAY-4086).  The C2/C5 sites are what these operations and the legacy-stack retirement
will absorb next - in that order.
