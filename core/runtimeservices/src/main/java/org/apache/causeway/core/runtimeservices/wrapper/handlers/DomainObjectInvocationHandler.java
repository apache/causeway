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
package org.apache.causeway.core.runtimeservices.wrapper.handlers;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import org.apache.causeway.applib.annotation.Where;
import org.apache.causeway.applib.exceptions.recoverable.InteractionException;
import org.apache.causeway.applib.id.LogicalType;
import org.apache.causeway.applib.services.wrapper.DisabledException;
import org.apache.causeway.applib.services.wrapper.HiddenException;
import org.apache.causeway.applib.services.wrapper.InvalidException;
import org.apache.causeway.applib.services.wrapper.events.CollectionAccessEvent;
import org.apache.causeway.applib.services.wrapper.events.InteractionEvent;
import org.apache.causeway.applib.services.wrapper.events.PropertyAccessEvent;
import org.apache.causeway.applib.services.wrapper.events.UsabilityEvent;
import org.apache.causeway.applib.services.wrapper.events.ValidityEvent;
import org.apache.causeway.applib.services.wrapper.events.VisibilityEvent;
import org.apache.causeway.commons.collections.Can;
import org.apache.causeway.commons.functional.IndexedFunction;
import org.apache.causeway.commons.internal.assertions._Assert;
import org.apache.causeway.commons.internal.base._Casts;
import org.apache.causeway.commons.internal.base._NullSafe;
import org.apache.causeway.commons.internal.collections._Arrays;
import org.apache.causeway.commons.internal.exceptions._Exceptions;
import org.apache.causeway.commons.internal.reflection._GenericResolver;
import org.apache.causeway.core.hull.MemberAccess;
import org.apache.causeway.core.hull.MemberAccessContext;
import org.apache.causeway.core.metamodel.consent.InteractionInitiatedBy;
import org.apache.causeway.core.metamodel.consent.InteractionResult;
import org.apache.causeway.core.metamodel.context.MetaModelContext;
import org.apache.causeway.core.metamodel.facets.ImperativeFacet;
import org.apache.causeway.core.metamodel.facets.ImperativeFacet.Intent;
import org.apache.causeway.core.metamodel.interactions.InteractionHead;
import org.apache.causeway.core.metamodel.interactions.InteractionUtils;
import org.apache.causeway.core.metamodel.interactions.managed.MemberInteraction.AccessIntent;
import org.apache.causeway.core.metamodel.interactions.vis.ObjectVisibilityContext;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.object.MmAssertionUtils;
import org.apache.causeway.core.metamodel.object.MmEntityUtils;
import org.apache.causeway.core.metamodel.object.MmUnwrapUtils;
import org.apache.causeway.core.metamodel.spec.ObjectSpecification;
import org.apache.causeway.core.metamodel.spec.feature.MemberHandle;
import org.apache.causeway.core.metamodel.spec.feature.MixedIn;
import org.apache.causeway.core.metamodel.spec.feature.MixedInMember;
import org.apache.causeway.core.metamodel.spec.feature.ObjectAction;
import org.apache.causeway.core.metamodel.spec.feature.ObjectMember;
import org.apache.causeway.core.metamodel.spec.feature.OneToManyAssociation;
import org.apache.causeway.core.metamodel.spec.feature.OneToOneAssociation;
import org.apache.causeway.core.runtime.wrap.WrapperInvocationHandler;
import org.apache.causeway.core.runtime.wrap.WrappingObject;
import org.apache.causeway.core.runtimeservices.wrapper.internal.CommandRecord;

import lombok.Getter;
import lombok.SneakyThrows;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;

@Slf4j
final class DomainObjectInvocationHandler
implements WrapperInvocationHandler {

    @Getter(onMethod_ = {@Override}) @Accessors(fluent=true)
    private final WrapperInvocationHandler.ClassMetaData classMetaData;
    @Getter(onMethod_ = {@Override}) @Accessors(fluent=true)
    private final String key;

    private final ObjectSpecification targetSpec;
    private final ProxyGenerator proxyGenerator;
    private final CommandRecord.Factory commandRecordFactory;

    DomainObjectInvocationHandler(
            final ObjectSpecification targetSpec,
            final ProxyGenerator proxyGenerator,
            final CommandRecord.Factory commandRecordFactory) {
        this.targetSpec = targetSpec;
        this.classMetaData = WrapperInvocationHandler.ClassMetaData.of(targetSpec.correspondingClass());
        this.proxyGenerator = proxyGenerator;
        this.key = targetSpec.correspondingClass().getName();
        this.commandRecordFactory = commandRecordFactory;
    }

    @Override
    public Object invoke(final WrapperInvocation wrapperInvocation) throws Throwable {

        final Object target = wrapperInvocation.origin().pojo();
        final Method method = wrapperInvocation.method();

        if (classMetaData().isObjectMethod(method)
                || isEnhancedEntityMethod(method))
            return method.invoke(target, wrapperInvocation.args());

        final ManagedObject targetAdapter = mmc().getObjectManager().adapt(target);

        if(!targetAdapter.specialization().isMixin()) {
            MmAssertionUtils.assertIsBookmarkSupported(targetAdapter);
        }

        checkObjectVisibility(wrapperInvocation, targetAdapter);

        if (classMetaData.isTitleMethod(method) )
            return handleTitleMethod(wrapperInvocation, targetAdapter);

        var resolvedMethod = _GenericResolver.resolveMethod(method, targetAdapter.objSpec().correspondingClass())
                .orElseThrow();

        if(!wrapperInvocation.origin().isFallback()) {
            if (classMetaData.isOriginMethod(method))
                return wrapperInvocation.origin();
            // save method, through the proxy
            if (classMetaData.isSaveMethod(method))
                return handleSaveMethod(wrapperInvocation, targetAdapter, targetAdapter.objSpec());
        }

        var objectMember = targetAdapter.objSpec().getMemberElseFail(resolvedMethod);
        var intent = ImperativeFacet.getIntent(objectMember, resolvedMethod);
        if(intent == Intent.CHECK_IF_HIDDEN || intent == Intent.CHECK_IF_DISABLED)
            throw _Exceptions.unsupportedOperation("Cannot invoke supporting method '%s'", objectMember.getId());

        if (intent == Intent.DEFAULTS || intent == Intent.CHOICES_OR_AUTOCOMPLETE)
            return method.invoke(target, wrapperInvocation.args());

        if (objectMember instanceof OneToOneAssociation prop) {

            if (intent == Intent.CHECK_IF_VALID || intent == Intent.MODIFY_PROPERTY_SUPPORTING)
                throw _Exceptions.unsupportedOperation("Cannot invoke supporting method for '%s'; use only property accessor/mutator", objectMember.getId());

            if (intent == Intent.ACCESSOR)
                return handleGetterMethodOnProperty(wrapperInvocation, targetAdapter, prop);

            if (intent == Intent.MODIFY_PROPERTY || intent == Intent.INITIALIZATION)
                return handleSetterMethodOnProperty(wrapperInvocation, targetAdapter, prop);
        }
        if (objectMember instanceof OneToManyAssociation coll) {

            if (intent == Intent.CHECK_IF_VALID)
                throw _Exceptions.unsupportedOperation("Cannot invoke supporting method '%s'; use only collection accessor/mutator", objectMember.getId());

            if (intent == Intent.ACCESSOR)
                return handleGetterMethodOnCollection(wrapperInvocation, targetAdapter, coll, objectMember.getId());
        }

        if (objectMember instanceof ObjectAction objectAction) {

            if (intent == Intent.CHECK_IF_VALID)
                throw _Exceptions.unsupportedOperation("Cannot invoke supporting method '%s'; use only the 'invoke' method", objectMember.getId());

            if(targetAdapter.objSpec().isMixin()) {
                final ManagedObject managedMixee = wrapperInvocation.origin().managedMixee();
                if (managedMixee == null)
                    throw _Exceptions.illegalState("Missing the required managedMixee for action '%s'", objectAction.getId());
                MmAssertionUtils.assertIsBookmarkSupported(managedMixee);

                final ObjectMember mixinMember = determineMixinMember(managedMixee, objectAction);

                if (mixinMember != null) {
                    if(mixinMember instanceof ObjectAction)
                        return handleActionMethod(wrapperInvocation, managedMixee, (ObjectAction)mixinMember);
                    if(mixinMember instanceof OneToOneAssociation) {
                        _Assert.assertEquals(0, wrapperInvocation.args().length);
                        return handleGetterMethodOnProperty(wrapperInvocation, managedMixee, (OneToOneAssociation)mixinMember);
                    }
                    if(mixinMember instanceof OneToManyAssociation) {
                        _Assert.assertEquals(0, wrapperInvocation.args().length);
                        return handleGetterMethodOnCollection(wrapperInvocation, managedMixee, (OneToManyAssociation)mixinMember, objectMember.getId());
                    }
                } else
                    throw _Exceptions.illegalState("Could not locate mixin member for action '%s' on spec '%s'", objectAction.getId(), targetAdapter.objSpec());
            }

            // this is just a regular non-mixin action.
            return handleActionMethod(wrapperInvocation, targetAdapter, objectAction);
        }

        throw _Exceptions.unsupportedOperation("Unknown member type '%s'", objectMember);
    }

    private static ObjectMember determineMixinMember(
            final ManagedObject domainObjectAdapter,
            final ObjectAction objectAction) {

        if(domainObjectAdapter == null) return null;

        var specification = domainObjectAdapter.objSpec();
        var objectActions = specification.streamAnyActions(MixedIn.INCLUDED);
        var objectAssociations = specification.streamAssociations(MixedIn.INCLUDED);

        final Stream<ObjectMember> objectMembers = Stream.concat(objectActions, objectAssociations);
        return objectMembers
                .filter(MixedInMember.class::isInstance)
                .map(MixedInMember.class::cast)
                .filter(mixedInMember->mixedInMember.hasMixinAction(objectAction))
                .findFirst()
                .orElse(null);

        // throw new RuntimeException("Unable to find the mixed-in action corresponding to " + objectAction.getIdentifier().toFullIdentityString());
    }

    private MemberAccessContext accessContext(final WrapperInvocation wrapperInvocation) {
        return new MemberAccessContext(
                wrapperInvocation.syncControl().isSkipRules()
                        ? InteractionInitiatedBy.FRAMEWORK
                        : InteractionInitiatedBy.USER,
                Where.ANYWHERE,
                AccessIntent.ACCESS);
    }

    private boolean isEnhancedEntityMethod(final Method method) {
        return targetSpec.entityFacet()
            .map(entityFacet->entityFacet.isProxyEnhancement(method))
            .orElse(false);
    }

    private Object handleTitleMethod(
            final WrapperInvocation wrapperInvocation,
            final ManagedObject targetAdapter) {

        var targetNoSpec = targetAdapter.objSpec();
        var titleContext = targetNoSpec
                .createTitleInteractionContext(targetAdapter, InteractionInitiatedBy.FRAMEWORK);
        var titleEvent = titleContext.createInteractionEvent();
        mmc().getWrapperFactory().notifyListeners(titleEvent);
        return titleEvent.getTitle();
    }

    private Object handleSaveMethod(
            final WrapperInvocation wrapperInvocation,
            final ManagedObject targetAdapter,
            final ObjectSpecification targetNoSpec) {

        runValidationTask(wrapperInvocation, ()->{
            var interactionResult =
                    targetNoSpec.isValidResult(targetAdapter, accessContext(wrapperInvocation).initiatedBy());
            notifyListenersAndVetoIfRequired(interactionResult);
        });

        var spec = targetAdapter.objSpec();
        if(spec.isEntity())
            return runExecutionTask(wrapperInvocation, ()->{
                    MmEntityUtils.persistInCurrentTransaction(targetAdapter);
                    return null;
                },
                ()->new ExceptionLogger("persist", targetAdapter));
        return null;
    }

    private Object handleGetterMethodOnProperty(
            final WrapperInvocation wrapperInvocation,
            final ManagedObject mo,
            final OneToOneAssociation prop) {

        zeroArgsElseThrow(wrapperInvocation.args(), "get");

        runValidationTask(wrapperInvocation, ()->{
            checkVisibility(wrapperInvocation, mo, prop);
        });

        return runExecutionTask(wrapperInvocation, ()->{

            var context = accessContext(wrapperInvocation);
            var currentReferencedAdapter = MemberHandle.Unsafe.get(mo, prop, context.initiatedBy());

            var currentReferencedObj = MmUnwrapUtils.single(currentReferencedAdapter);

            mmc().getWrapperFactory().notifyListeners(new PropertyAccessEvent(
                    mo.getPojo(),
                    prop.getFeatureIdentifier(),
                    currentReferencedObj));
            return currentReferencedObj;
        }, ()->new ExceptionLogger("getter " + prop.getId(), mo));
    }

    private Object handleSetterMethodOnProperty(
            final WrapperInvocation wrapperInvocation,
            final ManagedObject mo,
            final OneToOneAssociation prop) {

        var singleArg = singleArgUnderlyingElseNull(wrapperInvocation.args(), "setter");

        runValidationTask(wrapperInvocation, ()->{
            checkVisibility(wrapperInvocation, mo, prop);
            checkUsability(wrapperInvocation, mo, prop);
        });

        var argumentAdapter = prop.getObjectManager().adapt(singleArg);

        runValidationTask(wrapperInvocation, ()->{
            prop.isAssociationValid(
                    mo, argumentAdapter, accessContext(wrapperInvocation).initiatedBy())
                    .interactionResult()
                    .ifPresent(this::notifyListenersAndVetoIfRequired);
        });

        handleCommandListeners(wrapperInvocation, ()->commandRecordFactory
                .forProperty(InteractionHead.regular(mo), prop, argumentAdapter));

        return runExecutionTask(wrapperInvocation, ()->{
            MemberHandle.Unsafe.set(mo, prop, accessContext(wrapperInvocation).initiatedBy(), argumentAdapter);
            return null;
        }, ()->new ExceptionLogger("setter " + prop.getId(), mo));
    }

    private Object handleGetterMethodOnCollection(
            final WrapperInvocation wrapperInvocation,
            final ManagedObject mo,
            final OneToManyAssociation coll,
            final String memberId) {

        zeroArgsElseThrow(wrapperInvocation.args(), "get");

        runValidationTask(wrapperInvocation, ()->{
            checkVisibility(wrapperInvocation, mo, coll);
        });

        return runExecutionTask(wrapperInvocation, ()->{

            var context = accessContext(wrapperInvocation);
            var currentReferencedAdapter = MemberHandle.Unsafe.get(mo, coll, context.initiatedBy());

            var currentReferencedObj = MmUnwrapUtils.single(currentReferencedAdapter);

            var collectionAccessEvent = new CollectionAccessEvent(currentReferencedObj, coll.getFeatureIdentifier());

            if (currentReferencedObj instanceof Collection) {
                var collectionViewObject = wrapCollection(
                        (Collection<?>) currentReferencedObj,
                        coll);
                mmc().getWrapperFactory().notifyListeners(collectionAccessEvent);
                return collectionViewObject;
            } else if (currentReferencedObj instanceof Map) {
                var mapViewObject = wrapMap(
                        (Map<?, ?>) currentReferencedObj,
                        coll);
                mmc().getWrapperFactory().notifyListeners(collectionAccessEvent);
                return mapViewObject;
            }

            throw _Exceptions.illegalArgument("Collection type '%s' not supported by framework", currentReferencedObj.getClass().getName());
        }, ()->new ExceptionLogger("getter " + coll.getId(), mo));
    }

    private Collection<?> wrapCollection(
            final Collection<?> collectionToLookup,
            final OneToManyAssociation otma) {
        if(proxyGenerator == null)
            throw new IllegalStateException("Unable to create proxy for collection; "
                    + "proxyContextHandler not provided");
        return proxyGenerator.collectionProxy(collectionToLookup, otma);
    }

    private Map<?, ?> wrapMap(
            final Map<?, ?> mapToLookup,
            final OneToManyAssociation otma) {
        if(proxyGenerator == null)
            throw new IllegalStateException("Unable to create proxy for collection; "
                    + "proxyContextHandler not provided");
        return proxyGenerator.mapProxy(mapToLookup, otma);
    }

    private Object handleActionMethod(
            final WrapperInvocation wrapperInvocation,
            final ManagedObject targetAdapter,
            final ObjectAction objectAction) {

        var head = objectAction.interactionHead(targetAdapter);
        var objectManager = objectAction.getObjectManager();

        // adapt argument pojos to managed objects
        var argAdapters = objectAction.getParameterTypes().map(IndexedFunction.zeroBased((paramIndex, paramSpec)->{
            // guard against index out of bounds
            var argPojo = _Arrays.get(wrapperInvocation.args(), paramIndex).orElse(null);
            return argPojo!=null
                    ? objectManager.adapt(argPojo)
                    : ManagedObject.empty(paramSpec);
        }));

        runValidationTask(wrapperInvocation, ()->{
            checkVisibility(wrapperInvocation, targetAdapter, objectAction);
            checkUsability(wrapperInvocation, targetAdapter, objectAction);
            checkValidity(wrapperInvocation, head, objectAction, argAdapters);
        });

        handleCommandListeners(wrapperInvocation, ()->commandRecordFactory
                .forAction(head, objectAction, argAdapters));

        return runExecutionTask(wrapperInvocation, ()->{
            var context = accessContext(wrapperInvocation);

            var returnedAdapter = objectAction.execute(
                    head, argAdapters,
                    context.initiatedBy());
            return MmUnwrapUtils.single(returnedAdapter);
        }, ()->new ExceptionLogger("action " + objectAction.getId(), targetAdapter));
    }

    private void checkValidity(
            final WrapperInvocation wrapperInvocation,
            final InteractionHead head,
            final ObjectAction objectAction,
            final Can<ManagedObject> argAdapters) {
        objectAction
            .isArgumentSetValid(head, argAdapters, accessContext(wrapperInvocation).initiatedBy())
            .interactionResult()
            .ifPresent(this::notifyListenersAndVetoIfRequired);
    }

    private Object underlying(final Object arg) {
        if (arg instanceof WrappingObject wrappingObject)
            return wrappingObject.__causeway_origin().pojo();
        else
            return arg;
    }

    private void checkVisibility(
            final WrapperInvocation wrapperInvocation,
            final ManagedObject targetObjectAdapter,
            final ObjectMember objectMember) {
        new MemberAccess(targetObjectAdapter, objectMember, accessContext(wrapperInvocation))
            .visibility()
            .interactionResult()
            .ifPresent(this::notifyListenersAndVetoIfRequired);
    }

    private void checkUsability(
            final WrapperInvocation wrapperInvocation,
            final ManagedObject targetObjectAdapter,
            final ObjectMember objectMember) {
        new MemberAccess(targetObjectAdapter, objectMember, accessContext(wrapperInvocation))
            .usability()
            .interactionResult()
            .ifPresent(this::notifyListenersAndVetoIfRequired);
    }

    /**
     * Checks the object-level visibility of the target of the given {@code WrapperInvocation},
     * and vetoes the invocation (fail-closed) if the target object is hidden.
     *
     * <p>Mirrors the object-level visibility semantics of {@code MmVisibilityUtils.isVisible(..)},
     * with the following exemptions:
     * <ul>
     * <li>non-entities, e.g. view models; a mixin is not exempt: the mixee's visibility is checked instead</li>
     * <li>entities without an OID, i.e. transient or new; unreachable via {@code wrap(..)} regardless, so defensive</li>
     * <li>invocations not initiated by a user, e.g. framework; consistent with the hull</li>
     * </ul>
     */
    private void checkObjectVisibility(
            final WrapperInvocation wrapperInvocation,
            final ManagedObject targetAdapter) {
        var visibilityAdapter = targetAdapter;
        if(visibilityAdapter.objSpec().isMixin()) {
            // a mixin is not a security boundary: check the visibility of the mixee instead
            final ManagedObject managedMixee = wrapperInvocation.origin().managedMixee();
            if(managedMixee == null)
                throw _Exceptions.illegalState("Missing the required managedMixee for mixin '{}'", visibilityAdapter.objSpec());
            visibilityAdapter = managedMixee;
        }
        if(!visibilityAdapter.objSpec().isEntity())
            return;                                       // view models are exempt
        if(!MmEntityUtils.getEntityState(visibilityAdapter).hasOid())
            return;                                       // transient or new; defensive
        if(!accessContext(wrapperInvocation).initiatedBy().isUser())
            return;                                       // e.g. framework; consistent with hull
        var visibilityContext = ObjectVisibilityContext.createForRegular(
                visibilityAdapter, InteractionInitiatedBy.USER, Where.OBJECT_FORMS);
        var interactionResult = InteractionUtils.isVisibleResult(
                visibilityAdapter.objSpec(), visibilityContext);
        if(interactionResult.isVetoing())
            notifyListenersAndVetoIfRequired(interactionResult);
    }

    // -- NOTIFY LISTENERS

    private void notifyListenersAndVetoIfRequired(final InteractionResult interactionResult) {
        var interactionEvent = interactionResult.interactionEvent();

        mmc().getWrapperFactory().notifyListeners(interactionEvent);
        if (interactionEvent.isVeto())
            throw toException(interactionEvent);
    }

    /**
     * Wraps a {@link InteractionEvent#isVeto() vetoing}
     * {@link InteractionEvent} in a corresponding {@link InteractionException},
     * and returns it.
     */
    private InteractionException toException(final InteractionEvent interactionEvent) {
        if (!interactionEvent.isVeto())
            throw new IllegalArgumentException("Provided interactionEvent must be a veto");
        return switch (interactionEvent) {
            case ValidityEvent validityEvent -> new InvalidException(validityEvent);
            case VisibilityEvent visibilityEvent -> new HiddenException(visibilityEvent);
            case UsabilityEvent usabilityEvent -> new DisabledException(usabilityEvent);
            case null, default -> throw new IllegalArgumentException("Provided interactionEvent must be a VisibilityEvent, UsabilityEvent or a ValidityEvent");
        };
    }

    // -- HELPER

    private MetaModelContext mmc() {
        return targetSpec.getMetaModelContext();
    }

    private void runValidationTask(final WrapperInvocation wrapperInvocation, final Runnable task) {
        if(wrapperInvocation.syncControl().isSkipRules()) return;
        try {
            task.run();
        } catch(Exception ex) {
            handleException(wrapperInvocation, ex);
        }
    }

    /**
     * regardless of to be executed or not,
     * we inform any listeners of the execution intent (e.g. BackgroundExecutionService)
     */
    private void handleCommandListeners(
            final WrapperInvocation wrapperInvocation,
            final @Nullable Supplier<CommandRecord> commandRecordSupplier) {
        if(commandRecordSupplier!=null
                && wrapperInvocation.syncControl().commandListeners().isNotEmpty()) {
            var commandRecord = commandRecordSupplier.get();
            if(commandRecord==null) return;
            wrapperInvocation.syncControl().commandListeners()
                .forEach(listener->listener
                        .onCommand(
                                commandRecord.parentInteractionId(),
                                commandRecord.interactionContext(),
                                commandRecord.commandDto()));
        }
    }

    private <X> X runExecutionTask(
            final WrapperInvocation wrapperInvocation,
            final Supplier<X> task,
            final Supplier<ExceptionLogger> exceptionLoggerSupplier) {
        if(wrapperInvocation.syncControl().isSkipExecute()) return null;
        try {
            return task.get();
        } catch(Exception ex) {
            return _Casts.uncheckedCast(handleException(wrapperInvocation, ex, exceptionLoggerSupplier.get()));
        }
    }

    @SneakyThrows
    private Object handleException(
            final WrapperInvocation wrapperInvocation,
            final Exception ex) {
        var exceptionHandler = wrapperInvocation.origin().syncControl().exceptionHandler();
        return exceptionHandler.handle(ex);
    }

    private Object handleException(
            final WrapperInvocation wrapperInvocation,
            final Exception ex,
            final ExceptionLogger exceptionLogger) {
        log.error(exceptionLogger.msg(ex), ex);
        return handleException(wrapperInvocation, ex);
    }

    private Object singleArgUnderlyingElseNull(final Object[] args, final String name) {
        if (args.length != 1)
            throw _Exceptions.illegalArgument("Invoking '%s' should only have a single argument", name);
        var argumentObj = underlying(args[0]);
        return argumentObj;
    }

    private void zeroArgsElseThrow(final Object[] args, final String name) {
        if (!_NullSafe.isEmpty(args))
            throw _Exceptions.illegalArgument("Invoking '%s' should have no arguments", name);
    }

    record ExceptionLogger(String what, ManagedObject mo)  {
        String msg(final Exception ex) {
            LogicalType logicalType = mo.objSpec().logicalType();
            String id = mo.isBookmarkMemoized()
                    ? mo.getBookmarkElseFail().identifier()
                    : "<bookmark not memoized>";
            return "Failed to execute %s on '%s:%s'".formatted(what, logicalType.logicalName(), id);
        }
    }

}
