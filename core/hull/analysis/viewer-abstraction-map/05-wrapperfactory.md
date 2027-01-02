# 05 - WrapperFactory (programmatic hull client)

**Not a viewer**, but a first-class metamodel client: it wraps domain objects/services in proxies so that
application code can call members with Causeway's rules (visibility/usability/validity), events, and command
recording applied. It must become a hull client too.

**Modules.** `core/runtimeservices/.../wrapper/` (`WrapperFactoryDefault`, `handlers/DomainObjectInvocationHandler`,
`handlers/PluralInvocationHandler`, `handlers/ProxyGenerator`, `dispatchers/InteractionEventDispatcher*`,
`AsyncExecutor`, `AsyncExecutionFinisher`), `core/runtimeservices/.../command/CommandExecutorServiceDefault`,
`core/runtimeservices/.../ia/` (interaction id/dto/observation), and the API in
`api/applib/.../services/wrapper/` (events, `control/SyncControl`/`AsyncControl`/`ExceptionHandler`,
`HiddenException`/`DisabledException`/`InvalidException`, `listeners/InteractionAdapter`).

**Test gate.** `core/runtimeservices/src/test/.../wrapper/` (`WrapperFactoryDefaultTest`,
`handlers/ProxyCreatorTestUsingCodegenPlugin`, dom fixtures `employees`/`claims`),
`regressiontests/core-wrapperfactory` (`WrapperFactory_async_IntegTest`), command-executor tests,
`regressiontests/persistence-jpa` `WrapperFactoryMetaspaceMemoryLeakTest`.

## 1. Proxy mechanism

`WrapperFactoryDefault` (`@Service`, `HasMetaModelContext`) injects `FactoryService`, `ProxyFactoryService`,
`CommandDtoFactory`, `InteractionService`, `TransactionService`, `InteractionIdGenerator`.
`wrap(T domainObject, SyncControl)` / `wrapMixin(...)` create codegen proxies via `ProxyGenerator`
(built on `ProxyFactoryService`) and remember the origin pojo + sync control. Already-wrapped objects with an
equivalent sync control are returned as-is.

## 2. Event model

14 event types dispatched by class to `InteractionListener` methods (`WrapperFactoryDefault.init`):
`ObjectTitleEvent`, `PropertyVisibilityEvent`, `PropertyUsabilityEvent`, `PropertyAccessEvent`,
`PropertyModifyEvent`, `CollectionVisibilityEvent`, `CollectionUsabilityEvent`, `CollectionAccessEvent`,
`ActionVisibilityEvent`, `ActionUsabilityEvent`, `ActionArgumentEvent`, `ActionInvocationEvent`,
`ObjectValidityEvent`, `CollectionMethodEvent`.
Listeners are notified via `notifyListeners(...)`; a vetoing event throws (see below).
This event bus is a WrapperFactory-unique concern the hull must preserve (it has no viewer equivalent).

## 3. Invocation dispatch: `DomainObjectInvocationHandler` (562 lines)

`invoke(WrapperInvocation)`:

1. Object methods / proxy-enhanced entity methods -> pass through.
2. `targetAdapter = mmc().getObjectManager().adapt(target)`; assert bookmark supported (unless mixin).
3. Title / save / origin methods handled specially.
4. Resolve the Java method to a metamodel member: `_GenericResolver.resolveMethod(method, spec.correspondingClass())`
   then `targetAdapter.objSpec().getMemberElseFail(resolvedMethod)`.
5. `ImperativeFacet.getIntent(objectMember, resolvedMethod)` decides the branch:
   - `CHECK_IF_HIDDEN`/`CHECK_IF_DISABLED` -> unsupported
   - `DEFAULTS`/`CHOICES_OR_AUTOCOMPLETE` -> pass through to target
   - `OneToOneAssociation` + `ACCESSOR` -> `handleGetterMethodOnProperty`
   - `OneToOneAssociation` + `MODIFY_PROPERTY`/`INITIALIZATION` -> `handleSetterMethodOnProperty`
   - `OneToManyAssociation` + `ACCESSOR` -> `handleGetterMethodOnCollection`
   - `ObjectAction` -> `handleActionMethod` (mixin actions resolved via `determineMixinMember`/
     `MixedInMember.hasMixinAction`, `:193-212`)

**No object-level visibility check** on `targetAdapter` itself (member-level only) - see [S1].

## 4. Member access

- **Property get** (`handleGetterMethodOnProperty`, `:259-283`): `runValidationTask{checkVisibility(prop)}` then
  `MemberHandle.Unsafe.get(mo, prop, initiatedBy)` + `PropertyAccessEvent`.
- **Property set** (`handleSetterMethodOnProperty`, `:285-312`): checks `isVisible` + `isUsable` +
  `isAssociationValid(proposedValue)`, records a command (`commandRecordFactory.forProperty`), then
  `MemberHandle.Unsafe.set(mo, prop, initiatedBy, value)`.
- **Collection get** (`handleGetterMethodOnCollection`, `:315-370`): `Unsafe.get` + `CollectionAccessEvent` +
  `wrapCollection`/`wrapMap` (elements wrapped too).
- **Action** (`handleActionMethod`, `:372-405`): `objectAction.interactionHead(targetAdapter)`; adapt arg pojos
  via `objectManager.adapt`; `runValidationTask{checkVisibility, checkUsability, checkValidity(argSet)}`;
  command listener (`commandRecordFactory.forAction`); `runExecutionTask{objectAction.execute(head, argAdapters,
  initiatedBy)}`; unwrap result.

Checks (`:432-450`) call `objectMember.isVisible/isUsable(targetObjectAdapter, initiatedBy, where)` and
`objectAction.isArgumentSetValid(head, argAdapters, initiatedBy)`, each `.interactionResult().ifPresent(`
`notifyListenersAndVetoIfRequired)` - which notifies listeners and, if vetoing, throws.

## 5. Interaction context

- `InteractionInitiatedBy`: derived per invocation - `syncControl.isSkipRules() ? FRAMEWORK : USER`
  (`:214-218`). `SyncControl.isSkipRules` is documented as "skip checking business rules before executing".
- `Where`: hardcoded `Where.ANYWHERE` (`:430`) with an existing REVIEW comment asking for a caller-provided
  where context.

## 6. Veto -> exception mapping

`notifyListenersAndVetoIfRequired` (`:453-465`) + `toException` (`:466-477`):
`ValidityEvent` -> `InvalidException`, `VisibilityEvent` -> `HiddenException`,
`UsabilityEvent` -> `DisabledException` (WrapperFactory's own classes in `api/applib/.../services/wrapper/`).
Same names as GraphQL's exceptions but a different package - duplication [D8].

## 7. Command replay: `CommandExecutorServiceDefault`

Replays recorded commands against current state, deliberately with `InteractionInitiatedBy.FRAMEWORK` everywhere:
`objectAction.execute(head, args, FRAMEWORK)` (`:227`), `MemberHandle.Unsafe.set(mo, prop, FRAMEWORK, value)`
(`:266`), and visibility/usability/validity checks with FRAMEWORK (`:283-322`). This is intentional (replay is
framework-initiated) and must be preserved - a hull abstraction must allow an explicit FRAMEWORK context.

## 8. Overlap with viewers

WrapperFactory already does what the viewers do programmatically: resolve object -> check member consents ->
read/write/execute -> map veto to exception. It differs by (a) proxying instead of rendering, (b) the event bus,
(c) command recording/replay, (d) deriving initiatedBy from `SyncControl`. It does **not** use the handle API or
the `Managed*` stack - it calls `isVisible`/`isUsable`/`isArgumentSetValid` directly and uses `Unsafe` for access.

## 9. What moves into the hull (concrete)

| Hull concern | Source here | Notes |
|----------------|-------------|-------|
| `InteractionContext` | `getInteractionInitiatedBy` + hardcoded `Where.ANYWHERE` | make Where explicit (REVIEW comment wants this) |
| `ObjectResolution` | `objectManager.adapt(target)` in `invoke` | add visibility check (security fix, sign-off) |
| `MemberAccess` | `Unsafe.get/set` + check* methods | replace with checked handles where SyncControl allows |
| `ActionInvocation` | `handleActionMethod` pipeline | keep event + command hooks |
| `InteractionErrors` | `toException` mapping | align with hull sealed hierarchy |

WrapperFactory-unique concerns the hull must NOT absorb: the event bus, command recording/replay,
proxy generation, async execution. These stay in `core/runtimeservices`.

Gates: `WrapperFactoryDefaultTest`, `ProxyCreatorTestUsingCodegenPlugin`,
`regressiontests/core-wrapperfactory`, command-executor tests, and `core/mmtest`.