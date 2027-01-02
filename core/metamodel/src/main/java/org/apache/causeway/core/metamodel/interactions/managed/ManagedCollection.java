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
import java.util.stream.Stream;

import org.apache.causeway.applib.Identifier;
import org.apache.causeway.applib.annotation.Where;
import org.apache.causeway.commons.collections.Can;
import org.apache.causeway.core.metamodel.consent.InteractionInitiatedBy;
import org.apache.causeway.core.metamodel.facets.collections.CollectionFacet;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.feature.MemberHandle;
import org.apache.causeway.core.metamodel.spec.feature.ObjectAction;
import org.apache.causeway.core.metamodel.spec.feature.OneToManyAssociation;
import org.apache.causeway.core.metamodel.tabular.DataTableInteractive;

import lombok.Getter;
import org.jspecify.annotations.NonNull;

public final class ManagedCollection extends ManagedMember {

    // -- FACTORIES

    public static final ManagedCollection of(
            final @NonNull ManagedObject owner,
            final @NonNull OneToManyAssociation collection,
            final @NonNull Where where) {
        return new ManagedCollection(owner, collection, where);
    }

    public static final Optional<ManagedCollection> lookupCollection(
            final @NonNull ManagedObject owner,
            final @NonNull String memberId,
            final @NonNull Where where) {

        return ManagedMember.<OneToManyAssociation>lookup(owner.objSpec(), Identifier.Type.COLLECTION, memberId)
            .map(objectAction -> of(owner, objectAction, where));
    }

    // -- IMPLEMENTATION

    @Getter private final OneToManyAssociation collection;

    private ManagedCollection(
            final @NonNull ManagedObject owner,
            final @NonNull OneToManyAssociation collection,
            final @NonNull Where where) {

        super(owner, where);
        this.collection = collection;
    }

    @Override
    public OneToManyAssociation getMetaModel() {
        return getCollection();
    }

    @Override
    public Identifier.Type getMemberType() {
        return Identifier.Type.COLLECTION;
    }

    public Can<ObjectAction> getAssociatedActions() {
        return Can.ofStream(ObjectAction.Util.findForAssociation(getOwner().objSpec(), getCollection()));
    }

    public ManagedObject getCollectionValue() {
        // SECURITY (CAUSEWAY-4086, C5): a hidden collection discloses no value (was:
        // MemberHandle.Unsafe, gated elsewhere); matches the streamElements() contract.
        return getCollection().isVisible(getOwner(), InteractionInitiatedBy.USER, getWhere()).isAllowed()
                ? Optional.ofNullable(MemberHandle.Unsafe.get(getOwner(), getCollection(), InteractionInitiatedBy.USER))
                        .orElse(ManagedObject.empty(getElementType()))
                : ManagedObject.empty(getElementType());
    }

    // -- INTERACTION

    /**
     * If visibility is vetoed, returns an empty Stream.
     * @param interactionInitiatedBy
     * @return Stream of this collection's element values as to be used by the UI for representation
     */
    public Stream<ManagedObject> streamElements(final InteractionInitiatedBy interactionInitiatedBy) {
        // SECURITY (CAUSEWAY-4086, C5): honor the documented contract - if visibility is
        // vetoed, an empty Stream (was: MemberHandle.Unsafe regardless).  Only USER
        // initiates enforce visibility (see InteractionInitiatedBy); other initiators are
        // always authorized by contract and keep the prior behavior.
        final boolean visible = !interactionInitiatedBy.isUser()
                || getCollection().isVisible(getOwner(), interactionInitiatedBy, getWhere()).isAllowed();
        if(!visible) {
            return Stream.empty();
        }
        var valueAdapter = MemberHandle.Unsafe.get(getOwner(), getCollection(), interactionInitiatedBy);
        return CollectionFacet.streamAdapters(valueAdapter);
    }

    /**
     * If visibility is vetoed, returns an empty Stream.
     * @return Stream of this collection's element values as to be used by the UI for representation
     */
    public Stream<ManagedObject> streamElements() {
        return streamElements(InteractionInitiatedBy.USER);
    }

    public DataTableInteractive createDataTableModel() {
        return DataTableInteractive.forCollection(this);
    }

}
