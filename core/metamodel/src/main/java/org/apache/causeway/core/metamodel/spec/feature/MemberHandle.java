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
package org.apache.causeway.core.metamodel.spec.feature;

import java.util.Optional;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import org.apache.causeway.applib.annotation.Where;
import org.apache.causeway.commons.collections.Can;
import org.apache.causeway.commons.internal.base._Lazy;
import org.apache.causeway.core.metamodel.consent.Consent;
import org.apache.causeway.core.metamodel.consent.Consent.Veto;
import org.apache.causeway.core.metamodel.consent.InteractionInitiatedBy;
import org.apache.causeway.core.metamodel.interactions.managed.ManagedAction;
import org.apache.causeway.core.metamodel.interactions.managed.ParameterNegotiationModel;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.feature.MemberHandle.ActionHandle;
import org.apache.causeway.core.metamodel.spec.feature.MemberHandle.CollectionHandle;
import org.apache.causeway.core.metamodel.spec.feature.MemberHandle.PropertyHandle;

/**
 * Permission-gated handle for accessing a property or collection (ObjectAssociation).
 *
 * @since 4.0 {index}
 */
public sealed interface MemberHandle
permits PropertyHandle, CollectionHandle, ActionHandle{

    /**
     * Supports capability-gated member access.
     * Its only (permitted) type, is package private, so only types in same package can create instances.
     *
     * @since 4.0
     */
    public sealed interface Capability permits CapabilityRecord {
        ManagedObject mo();
        InteractionInitiatedBy initiatedBy();
    }

    /**
     * The visibility consent for this property or collection.
     */
    Consent visibility();

    /**
     * Who is initiating the access (USER, FRAMEWORK, PASS_THROUGH)
     */
    InteractionInitiatedBy initiatedBy();

    /**
     * The owning managed object.
     */
    ManagedObject mo();

    // -- IMPL

    /**
     * Permission-gated handle for accessing a collection (OneToManyAssociation).
     *
     * <p>This is analogous to Java's {@link java.lang.invoke.MethodHandle}: a capability
     * that must be acquired before accessing the underlying member.
     *
     * <p>Guards against unauthorized access by checking visibility.
     *
     * @param mo the owning managed object
     * @param coll the collection to access
     * @param initiatedBy who is initiating the access (USER, FRAMEWORK, PASS_THROUGH)
     * @param where the context of the access
     *
     * @since 4.0 {index}
     */
    public record CollectionHandle(
            ManagedObject mo,
            OneToManyAssociation coll,
            InteractionInitiatedBy initiatedBy,
            Where where,
            _Lazy<Consent> visibilityLazy) implements MemberHandle {

        public CollectionHandle(
            final ManagedObject mo,
            final OneToManyAssociation coll,
            final InteractionInitiatedBy initiatedBy,
            final Where where){
            this(mo, coll, initiatedBy, where,
                    _Lazy.threadSafe(()->initiatedBy.isPassThrough()
                            ? Consent.Allow.DEFAULT
                            : coll.isVisible(mo, initiatedBy, where)));
        }

        @Override
        public Consent visibility() {
            return visibilityLazy.get();
        }

        /**
         * Gets the current collection contents, if visible.
         *
         * @param onVeto callback invoked if access is denied
         * @return Optional containing collection contents, or empty if hidden
         */
        public Optional<ManagedObject> get(final Consumer<Veto> onVeto) {

            if(visibility().isVetoed()) {
                onVeto.accept((Veto)visibility());
                return Optional.empty();
            }

            return Optional.ofNullable(coll.get(new CapabilityRecord(mo, initiatedBy)));
        }
    }

    /**
     * Permission-gated handle for accessing a property (OneToOneAssociation).
     *
     * <p>This is analogous to Java's {@link java.lang.invoke.MethodHandle}: a capability
     * that must be acquired before accessing the underlying member.
     *
     * <p>Guards against unauthorized access by checking:
     * <ul>
     *   <li>Visibility (isVisible)</li>
     *   <li>Usability (isUsable)</li>
     *   <li>Validity (isAssociationValid) for set operations</li>
     * </ul>
     *
     * @param mo the owning managed object
     * @param prop the property to access
     * @param initiatedBy who is initiating the access (USER, FRAMEWORK, PASS_THROUGH)
     * @param where the context of the access
     *
     * @since 4.0 {index}
     */
    public record PropertyHandle(
            ManagedObject mo,
            OneToOneAssociation prop,
            InteractionInitiatedBy initiatedBy,
            Where where,
            _Lazy<Consent> visibilityLazy,
            _Lazy<Consent> usabilityLazy) implements MemberHandle {

        public PropertyHandle(
            final ManagedObject mo,
            final OneToOneAssociation prop,
            final InteractionInitiatedBy initiatedBy,
            final Where where){
            this(mo, prop, initiatedBy, where,
                    _Lazy.threadSafe(()->initiatedBy.isPassThrough()
                            ? Consent.Allow.DEFAULT
                            : prop.isVisible(mo, initiatedBy, where)),
                    _Lazy.threadSafe(()->initiatedBy.isPassThrough()
                            ? Consent.Allow.DEFAULT
                            : prop.isUsable(mo, initiatedBy, where)));
        }

        /**
         * The visibility consent for this property. (result memoized)
         */
        @Override
        public Consent visibility() {
            return visibilityLazy.get();
        }

        /**
         * The usability consent for this property. (result memoized)
         */
        public Consent usability() {
            return usabilityLazy.get();
        }

        /**
         * Validates a proposed value without setting it. (result not memoized)
         *
         * @param value the proposed value
         * @return consent result
         */
        public Consent validity(final ManagedObject valueAdapter) {
            return prop.isAssociationValid(mo, valueAdapter, initiatedBy());
        }

        /**
         * Gets the current property value, if visible.
         *
         * @param onVeto callback invoked if access is denied
         * @return Optional containing the value, or empty if hidden
         */
        public Optional<ManagedObject> get(final Consumer<Veto> onVeto) {

            if(visibility().isVetoed()) {
                onVeto.accept((Veto)visibility());
                return Optional.empty();
            }

            return Optional.ofNullable(prop.get(new CapabilityRecord(mo, initiatedBy)));
        }

        /**
         * Gets the default value for this property, if visible.
         *
         * @param onVeto callback invoked if access is denied
         * @return Optional containing the default value, or empty if hidden
         */
        public Optional<ManagedObject> getDefault(final Consumer<Veto> onVeto) {

            if(visibility().isVetoed()) {
                onVeto.accept((Veto)visibility());
                return Optional.empty();
            }

            return Optional.ofNullable(prop.getDefault(new CapabilityRecord(mo, initiatedBy)));
        }

        /**
         * Sets the value, if visible, usable, and valid.
         *
         * @param value the new value
         * @param onVeto callback invoked if access is denied
         * @return true if set succeeded, false otherwise
         */
        public boolean validateAndSet(
                final ManagedObject value,
                final Consumer<Veto> onVeto) {

            if(visibility().isVetoed()) {
                onVeto.accept((Veto)visibility());
                return false;
            }

            if(usability().isVetoed()) {
                onVeto.accept((Veto)usability());
                return false;
            }

            // check if the proposed value is valid
            final Consent validity = validity(value);
            if (validity.isVetoed()) {
                onVeto.accept((Veto)validity);
                return false;
            }

            prop.set(new CapabilityRecord(mo, initiatedBy), value);
            return true;
        }

        /**
         * Gets choices, if visible.
         *
         * @param onVeto callback invoked if access is denied
         * @return Can containing the choice options, or empty if hidden
         */
        public Can<ManagedObject> getChoices(final Consumer<Veto> onVeto) {

            if(visibility().isVetoed()) {
                onVeto.accept((Veto)visibility());
                return Can.empty();
            }

            return prop.getChoices(new CapabilityRecord(mo, initiatedBy));
        }

        /**
         * Gets autocomplete choices, if visible.
         *
         * @param onVeto callback invoked if access is denied
         * @return Can containing the choice options, or empty if hidden
         */
        public Can<ManagedObject> getAutoComplete(@Nullable final String searchArg, final Consumer<Veto> onVeto) {

            if(visibility().isVetoed()) {
                onVeto.accept((Veto)visibility());
                return Can.empty();
            }

            return prop.getAutoComplete(new CapabilityRecord(mo, initiatedBy), searchArg);
        }
    }

    record ActionHandle(
            ManagedObject mo,
            ObjectAction act,
            InteractionInitiatedBy initiatedBy,
            Where where,
            _Lazy<Consent> visibilityLazy) implements MemberHandle {

        public ActionHandle(
                final ManagedObject mo,
                final ObjectAction act,
                final InteractionInitiatedBy initiatedBy,
                final Where where){
                this(mo, act, initiatedBy, where,
                        _Lazy.threadSafe(()->initiatedBy.isPassThrough()
                                ? Consent.Allow.DEFAULT
                                : act.isVisible(mo, initiatedBy, where)));
            }

        /**
         * The visibility consent for this action. (result memoized)
         */
        @Override
        public Consent visibility() {
            return visibilityLazy.get();
        }

        public Optional<ManagedObject> getDefault(
                final ObjectActionParameter param,
                final Can<ManagedObject> pendingArgs,
                final Consumer<Veto> onVeto) {

            if (visibility().isVetoed()) {
                onVeto.accept((Veto) visibility());
                return Optional.empty();
            }

            var capability = new CapabilityRecord(mo, initiatedBy);
            return parameterNegotiationModel(pendingArgs)
                    .map(neg->param.getDefault(capability, neg));
        }

        public Can<ManagedObject> getChoices(
                final ObjectActionParameter param,
                final Can<ManagedObject> pendingArgs,
                final Consumer<Veto> onVeto) {

            if (visibility().isVetoed()) {
                onVeto.accept((Veto) visibility());
                return Can.empty();
            }

            var capability = new CapabilityRecord(mo, initiatedBy);
            return parameterNegotiationModel(pendingArgs)
                    .map(neg->param.getChoices(capability, neg))
                    .orElseGet(Can::empty);
        }

        public Can<ManagedObject> getAutoComplete(
                final ObjectActionParameter param,
                final Can<ManagedObject> pendingArgs,
                final String searchArg,
                final Consumer<Veto> onVeto) {

            if (visibility().isVetoed()) {
                onVeto.accept((Veto) visibility());
                return Can.empty();
            }

            var capability = new CapabilityRecord(mo, initiatedBy);
            return parameterNegotiationModel(pendingArgs)
                    .map(neg->param.getAutoComplete(capability, neg, searchArg))
                    .orElseGet(Can::empty);
        }

        private Optional<ParameterNegotiationModel> parameterNegotiationModel(
                final Can<ManagedObject> pendingArgs) {
            return Optional.of(ParameterNegotiationModel.of(
                    ManagedAction.of(mo, act, where), pendingArgs));
        }
    }


    /**
     * Bypasses visibility, usability and validity checks.
     *
     * <p>Use only when the caller has already established the required consent
     * (eg serialization, or framework-initiated access); for user-initiated access
     * use the consent-checked methods of {@link PropertyHandle} and {@link CollectionHandle}.
     */
    public static final class Unsafe {
        /**
         * Gets the current value, ignoring whether visible.
         */
        public static ManagedObject get(final ManagedObject mo, final ObjectAssociation assoc, final InteractionInitiatedBy initiatedBy) {
            return assoc.get(new CapabilityRecord(mo, initiatedBy));
        }

        /**
         * Sets the value ignoring whether visible, usable, or valid.
         * @param value the new value
         */
        public static ManagedObject set(
                final ManagedObject mo, final OneToOneAssociation prop, final InteractionInitiatedBy initiatedBy,
                final ManagedObject value) {
            return prop.set(new CapabilityRecord(mo, initiatedBy), value);
        }

        public static ManagedObject getDefault(final ManagedObject mo, final OneToOneAssociation prop, final InteractionInitiatedBy initiatedBy) {
            return prop.getDefault(new CapabilityRecord(mo, initiatedBy));
        }

        public static void toDefault(final ManagedObject mo, final OneToOneAssociation prop, final InteractionInitiatedBy initiatedBy) {
            prop.toDefault(new CapabilityRecord(mo, initiatedBy));
        }

        public static Can<ManagedObject> getChoices(final ManagedObject mo,
                final OneToOneAssociation prop, final InteractionInitiatedBy initiatedBy) {
            return prop.getChoices(new CapabilityRecord(mo, initiatedBy));
        }

        public static Can<ManagedObject> getAutoComplete(final ManagedObject mo,
                final OneToOneAssociation prop, final String searchArg,
                final InteractionInitiatedBy initiatedBy) {
            return prop.getAutoComplete(new CapabilityRecord(mo, initiatedBy), searchArg);
        }

        public static ManagedObject getDefault(
                final ParameterNegotiationModel pendingArgs,
                final ObjectActionParameter param,
                final InteractionInitiatedBy initiatedBy) {
            var mo = pendingArgs.getActionTarget();
            return param.getDefault(new CapabilityRecord(mo, initiatedBy), pendingArgs);
        }

        public static Can<ManagedObject> getChoices(
                final ParameterNegotiationModel pendingArgs,
                final ObjectActionParameter param,
                final InteractionInitiatedBy initiatedBy) {
            var mo = pendingArgs.getActionTarget();
            return param.getChoices(new CapabilityRecord(mo, initiatedBy), pendingArgs);
        }

        public static Can<ManagedObject> getAutoComplete(
                final ParameterNegotiationModel pendingArgs,
                final ObjectActionParameter param,
                final InteractionInitiatedBy initiatedBy,
                final String searchArg) {
            var mo = pendingArgs.getActionTarget();
            return param.getAutoComplete(new CapabilityRecord(mo, initiatedBy), pendingArgs, searchArg);
        }
    }

}
