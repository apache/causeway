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
package org.apache.causeway.core.metamodel.interactions.managed;

import java.util.Optional;
import java.util.function.Consumer;

import org.apache.causeway.applib.annotation.Where;
import org.apache.causeway.commons.internal.base._Lazy;
import org.apache.causeway.commons.internal.base._Strings;
import org.apache.causeway.core.metamodel.consent.Consent;
import org.apache.causeway.core.metamodel.consent.Consent.Veto;
import org.apache.causeway.core.metamodel.consent.InteractionInitiatedBy;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.feature.OneToOneAssociation;

/**
 * Guards property access against unauthorized access.
 *
 * Similar to {@link ManagedProperty}, but provides better support for imperative code flow.
 */
public record PropertyAccessHandler(
        ManagedObject mo,
        OneToOneAssociation prop,
        InteractionInitiatedBy initiatedBy,
        Where where,
        _Lazy<Consent> visibilityLazy,
        _Lazy<Consent> usabilityLazy) {

    public PropertyAccessHandler(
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

    public Consent visibility() {
        return visibilityLazy.get();
    }

    public Consent usability() {
        return usabilityLazy.get();
    }

    // result not memoized
    public Consent validity(final ManagedObject valueAdapter) {
        return prop.isAssociationValid(mo, valueAdapter, initiatedBy());
    }

    /**
     * Optionally the outcome of get operation based on succeeded.
     * (Will not attempt, if hidden.)
     */
    public Optional<ManagedObject> get(final Consumer<Veto> onVeto) {

        if(visibility().isVetoed()) {
            onVeto.accept((Veto)visibility());
            return Optional.empty();
        }

        return Optional.of(prop.get(mo, initiatedBy()));
    }

    /**
     * Whether set operation succeeded. (Will not attempt, if hidden or not usable or not valid.)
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
        if (validity.isAllowed()) {
            try {
                prop.set(mo, value, initiatedBy());
                return true;
            } catch (final IllegalArgumentException ex) {
                onVeto.accept(new Veto(_Strings.nullToEmpty(ex.getMessage())));
                return false;
            }
        }
        onVeto.accept((Veto)validity);
        return false;
    }

}
