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
import org.apache.causeway.core.metamodel.consent.Consent;
import org.apache.causeway.core.metamodel.consent.Consent.Veto;
import org.apache.causeway.core.metamodel.consent.InteractionInitiatedBy;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.feature.OneToManyAssociation;

/**
 * Guards collection access against unauthorized access.
 *
 * Similar to {@link ManagedProperty}, but provides better support for imperative code flow.
 */
public record CollectionAccessHandler(
        ManagedObject mo,
        OneToManyAssociation coll,
        InteractionInitiatedBy initiatedBy,
        Where where,
        _Lazy<Consent> visibilityLazy) {

    public CollectionAccessHandler(
        final ManagedObject mo,
        final OneToManyAssociation coll,
        final InteractionInitiatedBy initiatedBy,
        final Where where){
        this(mo, coll, initiatedBy, where,
                _Lazy.threadSafe(()->initiatedBy.isPassThrough()
                        ? Consent.Allow.DEFAULT
                        : coll.isVisible(mo, initiatedBy, where)));
    }

    public Consent visibility() {
        return visibilityLazy.get();
    }

    /**
     * Optionally the outcome of get operation based on success.
     * (Will not attempt, if hidden.)
     */
    public Optional<ManagedObject> get(final Consumer<Veto> onVeto) {

        if(visibility().isVetoed()) {
            onVeto.accept((Veto)visibility());
            return Optional.empty();
        }

        return Optional.of(coll.get(mo, initiatedBy()));
    }

}
