# 03 - RestfulObjects Viewer

**Modules.** `viewers/restfulobjects/rendering` (repr renderers, conneg, swagger, context),
`viewers/restfulobjects/viewer` (JAX-RS resources, exhandling, webmodule),
`viewers/restfulobjects/applib` (`JsonRepresentation`, `RestfulRequest/Response`),
`viewers/restfulobjects/client` (client library - out of scope for the hull).
`rendering` depends on `core-runtime`; `viewer` on `core-webapp` + `viewer-commons-services`.

**Test gate.** `viewers/restfulobjects/test`: 4 scenario e2e files (`Department_IntegTest`, `HomePage_IntegTest`,
`Staff_IntegTest`, `Abstract_IntegTest` + manifest) plus unit tests spread across `applib`/`rendering`/`viewer`
(`JsonRepresentation*`, `ResourceContext_*`, `JsonValueEncoder*`, `LinkFollowSpecsTest`, `OpenApiModelFactoryTest`,
`ObjectActionArgHelperReferenceTest`, `ObjectAdapterUpdateHelper_Test`, session-filter tests). Medium gate;
the scenario e2e coverage is thin compared to GraphQL.

## 1. Interaction context: `ResourceContext`

`rendering/context/ResourceContext.java` is a record implementing `IResourceContext extends HasMetaModelContext`.
Fields: `metaModelContext`, `resourceDescriptor`, `httpHeaders`, servlet request/response,
`applicationAbsoluteBase`, `restfulAbsoluteBase`, `followLinks`, `isValidateOnly`,
**`interactionInitiatedBy`**, `queryStringAsJsonRepr`, `objectAdapterLinkTo`, `rendered` (eager-render loop guard).

- `interactionInitiatedBy()` is **hardcoded `USER`** at construction in `ResourceAbstract.resourceContext(...)` (~:203).
- `where()` delegates to `resourceDescriptor().where()` (`:130-132`) - RO is the only client that derives `Where`
  per request rather than hardcoding it.
- `objectAdapterForOidFromHref` (`IResourceContext.java:98-102`): url-decode -> `Bookmark.parse` ->
  `objectManager.loadObject` (no visibility filter - see [S1]).
- `intent()` (view/edit/event serialization) comes from the `ResourceDescriptor`.

## 2. Object resolution

`ResourceAbstract.objectAdapterFor` (~:150-160): `Bookmark.forLogicalTypeNameAndIdentifier` ->
`objectManager.loadObject(bookmark)` -> filter out null/unspecified/empty -> else 404 `RestfulObjectsApplicationException`.
**No `MmVisibilityUtils.isVisible` check** - an invisible-but-existing entity is distinguishable from a missing one
by the 200-vs-404 difference (the same disclosure CAUSEWAY-4050 closed in GraphQL).

## 3. Member rendering + consent

`rendering/domainobjects/` renderers build the JSON representations:

- `AbstractObjectMemberReprRenderer` - base; `usability()`/`visibility()` at `:302-308` call
  `objectMember.isUsable/isVisible(objectAdapter, getInteractionInitiatedBy(), where)` directly (not via handles).
  `putDisabledReasonIfDisabled` (`:277-282`) exposes the usability reason unless suppressed by config.
- `ObjectPropertyReprRenderer` - value via `MemberHandle.Unsafe.get(objectAdapter, objectMember, initiatedBy)`
  (`:79`); choices via `MemberHandle.Unsafe.getChoices` (`:165`); mutator links gated on
  `usability().isVetoed()` (`:146`).
- `ObjectCollectionReprRenderer` - value via `MemberHandle.Unsafe.get` (`:91`) + `CollectionFacet.streamAdapters`;
  link-follow uses `ManagedCollection.of(...)` (`:133`).
- `ObjectActionReprRenderer` - `ManagedAction.of(objectAdapter, objectMember, where)` (`:81`, `:125`).
- `DomainObjectReprRenderer` - orchestrates; link-follow paths use `ManagedProperty.of` (`:327`),
  `ManagedCollection.of` (`:368`), `ManagedAction.of` (`:395`).

So RO reads values through **`MemberHandle.Unsafe`** (bypassing consent, relying on the preceding
visibility/usability checks in the same renderer) and through the **legacy `Managed*`** stack for link-following.

## 4. Action invocation

`viewer/resources/_DomainResourceHelper.invokeAction` (~:196-300) is the full pipeline:

```java
var actionInteraction = ActionInteraction.start(objectAdapter, actionId, where)
    .checkVisibility()
    .checkUsability(intent)
    .checkSemanticConstraint(semanticConstraint);
var pendingArgs = actionInteraction.startParameterNegotiation().orElse(null);
// ... ObjectActionArgHelper.parseArguments(...) per parameter,
//     pendingArgs.validateParameterSetForParameters(),
//     pendingArgs.validateParameterSetForAction(),
// ... if (resourceContext.isValidateOnly()) return 204;
var resultOrVeto = actionInteraction.invokeWith(pendingArgs);
// ... new Result(...); ObjectAndActionInvocation.of(...); representationService.actionResult(...);
// ... transactionService.flushTransaction();
```

`ObjectAdapterAccessHelper` (`viewer/resources`) exposes the same checks for single members:
`getObjectActionThatIsVisibleForIntentAndSemanticConstraint`, `getPropertyThatIsVisibleForIntent`,
`getCollectionThatIsVisibleForIntent` - all via `*Interaction.start(...).checkVisibility().checkUsability(intent)`
`.getManaged*ElseThrow(InteractionFailureHandler::onFailure)`.

`ObjectActionArgHelper.parseArguments` builds `Can<Railway<InteractionVeto, ManagedObject>>` per parameter using
`JsonParserHelper` against each `ObjectActionParameter` element spec; unknown argument ids -> 400.

## 5. Writes

`viewer/resources/ObjectAdapterUpdateHelper.copyOverProperties`: streams
`mo.objSpec().streamProperties(MixedIn.EXCLUDED)`, and for each property mints a **checked** handle:

```java
final var propHandle = new PropertyHandle(mo, prop, resourceContext.interactionInitiatedBy(), resourceContext.where());
if (propHandle.visibility().isVetoed())
    return OK; // silently ignore; do not acknowledge the property's existence
```

Then usability/parse/set. This is RO's only checked-handle usage - the write path is more secure than its read path.

## 6. Swagger / service descriptions

`rendering/service/swagger/SwaggerServiceDefault` + `internal/OpenApiModelFactory` (+ `Tagger`) generate OpenAPI
from the metamodel. `ContentNegotiationServiceOrgApacheCausewayV2` handles conneg and uses
`ManagedCollection.of` (`:335`) / `ManagedProperty.of` (`:363`).

## 7. Error mapping

`rendering/exhandling/`: `ExceptionMapperForRestfulObjects`, `ExceptionDetail`, `ExceptionPojo`,
`ExceptionResponseFactory`, `FailureUtil`. `viewer/resources/InteractionFailureHandler` maps
`InteractionVeto` -> `RestfulObjectsApplicationException` with the right HTTP status (and collects per-parameter
invalids via `collectParameterInvalid`).

## 8. Legacy-stack footprint

Heavy: `ManagedProperty`/`ManagedCollection`/`ManagedAction` + `ActionInteraction`/`PropertyInteraction`/
`CollectionInteraction` + `ParameterNegotiationModel` are used across rendering (link-follow), invocation, and
conneg. `MemberHandle.Unsafe` is used for value reads in renderers. Checked handles only in `ObjectAdapterUpdateHelper`.

## 9. What moves into the hull (concrete)

| Hull concern | Source here | Notes |
|-------------|-------------|-------|
| `InteractionContext` | `ResourceContext.interactionInitiatedBy()/where()` | RO already has the right shape; make it wrap the hull record |
| `ObjectResolution` | `ResourceAbstract.objectAdapterFor` + `IResourceContext.objectAdapterForOidFromHref` | add visibility check (security fix, needs sign-off) |
| `MemberAccess` | renderer value/choices reads (`Unsafe.get`/`getChoices`) + `AbstractObjectMemberReprRenderer.usability/visibility` | preserve check-then-access |
| `ActionInvocation` | `_DomainResourceHelper.invokeAction` pipeline | the most complete pipeline of all clients |
| `InteractionErrors` | `InteractionFailureHandler` + `exhandling/*` | adapter maps vetoes to RO exceptions |

Gates: `viewers/restfulobjects/test` scenarios must stay green; add an invisible-object scenario when adopting
`ObjectResolution` (currently none exists).
