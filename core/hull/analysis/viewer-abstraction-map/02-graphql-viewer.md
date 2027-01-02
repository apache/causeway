# 02 - GraphQL Viewer (hull seed target - first consumer since CAUSEWAY-4086)

**Modules.** `viewers/graphql/model` (domain, registry, marshallers, fetchers, context, exceptions, application),
`viewers/graphql/viewer` (ResourceController, auth, integration), `viewers/graphql/applib`.
`model` depends on `viewer-commons-model` + `graphql-applib`; `viewer` on `core-webapp`.

**Test gate.** `viewers/graphql/test` (36 test files, ~28 e2e `*_IntegTest`) + `viewers/graphql/test2`
(5 files incl. `VerifySchemaIntegTest`, `PrintSchemaIntegTest`). Strongest gate of all clients - the reason it is
the chosen seed for the new abstraction.

## 1. Access abstraction: `RichMemberAccess`

`domain/rich/query/RichMemberAccess.java` (package-private `@UtilityClass`) is the de-facto access layer.
For each member kind it resolves the source object and mints a **checked handle**, then converts a visibility veto
into `HiddenException`:

```java
Optional<PropertyHandle> lookupVisibleSource(env, OneToOneAssociation prop, Context context) {
    return lookupSource(environment, context)
            .map(mo -> new PropertyHandle(mo, prop, InteractionInitiatedBy.USER, Where.ANYWHERE))
            .filter(propHandle -> {
                if (propHandle.visibility().isVetoed())
                    throw new HiddenException(prop.getFeatureIdentifier());
                return true;
            });
}
```

Identical shapes for `CollectionHandle` (OneToManyAssociation) and `ActionHandle` (ObjectAction).
`lookupSource` resolves the source pojo from the `DataFetchingEnvironment` via `BookmarkedPojo.sourceFrom` and
`context.specificationLoader.loadSpecification(...)`, then adapts.

**Callers** (~15): `RichPropertyGetClobAbstract`, `RichPropertyGetBlob`, `RichPropertyAutoComplete(Window)`,
`RichPropertyChoices`, `RichAssociationGet`, `RichCollectionGet`, `RichActionParamsParamDefault`,
`RichActionParamsParamAutoComplete(Window)`, etc.

Key property: **GraphQL is the only client that uses checked handles for reads.** It never calls
`MemberHandle.Unsafe` in main code (verified by grep).

## 2. Interactors (schema-generation seam)

`domain/common/interactors/` defines five small interfaces:

- `ObjectInteractor extends SchemaTypeProvider, ObjectSpecificationProvider`
- `MemberInteractor<T extends ObjectMember> extends ObjectInteractor, ObjectMemberProvider<T>`
- `PropertyInteractor extends MemberInteractor<OneToOneAssociation>` - adds `addGqlArgument(...)`
- `ActionInteractor extends MemberInteractor<ObjectAction>` - adds `addGqlArguments(...)` and
  `argumentManagedObjectsFor(env, action, bookmarkService)`
- `ActionParamInteractor`

These are the seam between the metamodel and the GraphQL schema builder (`TypeMapper`, `GraphQLTypeRegistry`,
`registry/`). They carry no consent logic themselves - consent lives in the fetchers (`Rich*`/`Simple*`).

## 3. Context

`context/Context.java` (`@Component`) aggregates: `bookmarkService`, `specificationLoader`, `typeMapper`,
`serviceRegistry`, `causewayConfiguration`, `causewaySystemEnvironment`, `objectManager`, `graphQLTypeRegistry`,
`applicationEntryService`, plus `domainServiceByTypeName` / `domainObjectByTypeName` maps and a lazily computed
`logicalTypeNames` enum. `objectSpecifications(predicate)` filters the snapshot by view-model/entity/abstract/
managed-bean contribution and API scope.

There is **no per-request interaction context object** (unlike RO's `ResourceContext`): fetchers hardcode
`InteractionInitiatedBy.USER` and `Where.ANYWHERE` - ~40 `USER` references across 21 files, with 9
handle-construction sites (3 in `RichMemberAccess` alone). This is the main thing a hull
`InteractionContext` would replace.

## 4. Object resolution + CAUSEWAY-4050

Two resolvers turn `id`/`ref` inputs into pojos:

- `domain/common/query/ObjectFeatureUtils.asPojo` - used by rich/simple mutations and queries
- `domain/simple/query/SimpleAction.asPojo` (`:201`) - used by the simple API's action invocation; resolves
  `ref` via `BookmarkedPojo` in-context and `id` via bookmark lookup (with `logicalTypeName` for abstract
  types); filters via the hull's `ObjectResolution`

Both: bookmark-or-id -> `bookmarkService.lookup` -> spec-compatibility -> visibility filter. Since
CAUSEWAY-4086 both resolvers delegate to the hull's `ObjectResolution` - `ObjectFeatureUtils.asPojo`
uses `pojoIfCompatibleAndVisible` (ref branch) and the type-checking `resolvePojo` overload (id branch);
`SimpleAction.asPojo` uses the visibility-only `resolvePojo` (no type check, behavior-preserving):

```java
// ObjectFeatureUtils.asPojo, 'ref' branch
return ObjectResolution.pojoIfCompatibleAndVisible(
        context.objectManager, declaredType,
        bookmarkedPojo != null ? bookmarkedPojo.getTargetPojo() : null,
        InteractionInitiatedBy.USER);

// ObjectFeatureUtils.asPojo, 'id' branch
return bookmark.flatMap(b -> ObjectResolution.resolvePojo(
        context.bookmarkService, context.objectManager, b,
        declaredType, InteractionInitiatedBy.USER));
```

`CommonMetaFetcher` uses the hull directly too: `visibleNavigableParent` (fail-closed breadcrumbs) and
`managedObject()` -> `ObjectResolution.resolveManagedObject` (empty for invisible/stale).

An invisible object is represented as "empty" so its existence is not disclosed (`ObjectFeatureUtils` javadoc).
CAUSEWAY-4050 had to patch both `asPojo` resolvers (`ObjectFeatureUtils.java` + `SimpleAction.java`) in
lockstep - direct evidence of the duplication. The hull's `ObjectResolution` now exists; CAUSEWAY-4086
deduped both `asPojo` implementations into it, and `ObjectVisibility_IntegTest` (6 tests) guards the
resulting behavior.
New fixtures at CAUSEWAY-4050: `test/domain/dept/Archive.java`, `ArchiveRepository.java`,
`e2e/special/ObjectVisibility_IntegTest.java` (253 lines) + `schema.gql` additions.

## 5. Writes

`domain/rich/query/RichPropertySet.fetchData` is the canonical write path:

1. Resolve source pojo -> spec -> `ManagedObject.adaptSingular(spec, sourcePojo)`
2. Adapt the argument: `ManagedObject.adaptProperty(prop, argumentValue)`
3. `new PropertyHandle(mo, prop, USER, ANYWHERE)`
4. `visibility()` veto -> `HiddenException`; `usability()` veto -> `DisabledException`
5. (then validity + set via the handle)

Simple-API equivalents: `SimpleMutationForProperty`, `SimplePropertyLobAbstract`, `SimpleMutationForAction` -
the latter two also carry CAUSEWAY-4050 visibility filters.

## 6. Action invocation

`domain/rich/mutation/RichMutationForAction` + `SimpleMutationForAction` + `SimpleAction`:
checked `ActionHandle` for visibility/usability, argument adaptation via
`ActionInteractor.argumentManagedObjectsFor`, then execute. `RichActionInvokeResult` maps the result.
Parameter defaults/choices/autocomplete: `RichActionParams*` via `ActionHandle`/`RichMemberAccess`.

Domain services: `application/ApplicationEntryService` - the **only** GraphQL user of the legacy stack
(`ManagedAction.lookupAction(serviceAdapter, actionId, Where.EVERYWHERE)` at `:241`), plus the
belt-and-braces home visibility check at `:188-193` (FRAMEWORK then USER; the FRAMEWORK line is redundant).

## 7. Collections

`RichCollectionGet` via checked `CollectionHandle`. Windowing/paging: `RichCollectionWindow` uses the legacy
`ManagedCollection.of(managedObject, association, Where.ANYWHERE).createDataTableModel()` (`:129`) -
i.e. data-table rendering still goes through the legacy stack. `CollectionWindowConfiguration` governs limits.

## 8. Error mapping

`model/exceptions/`: `InteractionException` (base), `HiddenException`, `DisabledException`, `InvalidException`,
`InvalidAutoCompleteWindowException`, `InvalidCollectionWindowException`.
Thrown from fetchers on veto; GraphQL maps them to errors in the response. Same class *names* as WrapperFactory's
own exceptions in `api/applib/.../services/wrapper/` (different packages) - see duplication [D8].

## 9. Legacy-stack footprint (what a hull migration must absorb)

- `ApplicationEntryService` - `ManagedAction.lookupAction` (domain services)
- `RichCollectionWindow` - `ManagedCollection.of(...).createDataTableModel()` (data tables)
- Everything else already uses handles.

## 10. What moves into the hull first (concrete)

| Hull concern | Source here |
|--------------|-------------|
| `ObjectResolution` | **landed (CAUSEWAY-4086)**: `isObjectVisible` + `CommonMetaFetcher` delegate to the hull; remaining: dedupe `ObjectFeatureUtils.asPojo` + `SimpleAction.asPojo` into it |
| `ObjectFacade` | (considered and dropped, CAUSEWAY-4086) a facade hiding resolution/visibility/member-access/invocation details; no rich client fit - see [07-proposal.md](07-proposal.md) section 2 |
| `MemberAccess` | `RichMemberAccess` (all three `lookupVisibleSource` overloads) |
| `InteractionContext` | replace the hardcoded `USER`/`ANYWHERE` (~40 `USER` references across 21 files) |
| `ActionInvocation` | `RichMutationForAction` / `SimpleMutationForAction` pipelines |
| `InteractionErrors` | `model/exceptions/*` (adapter maps to GraphQL errors) |

Gates: `viewers/graphql/test` + `viewers/graphql/test2` must stay green at every step;
`ObjectVisibility_IntegTest`, `SimpleVisibility_IntegTest`, `RichVisibility_IntegTest`,
`DepartmentMutating_IntegTest`, `DeptHeadMutating_IntegTest` are the security-relevant ones.