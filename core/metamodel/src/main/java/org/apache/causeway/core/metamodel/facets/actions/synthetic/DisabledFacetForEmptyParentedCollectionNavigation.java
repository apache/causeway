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
package org.apache.causeway.core.metamodel.facets.actions.synthetic;

import java.util.Optional;

import org.apache.causeway.applib.annotation.Where;
import org.apache.causeway.core.metamodel.consent.Consent.VetoReason;
import org.apache.causeway.core.metamodel.facets.collections.CollectionFacet;
import org.apache.causeway.core.metamodel.facets.members.disabled.DisabledFacetAbstract;
import org.apache.causeway.core.metamodel.interactions.use.UsabilityContext;
import org.apache.causeway.core.metamodel.object.ManagedObjects;
import org.apache.causeway.core.metamodel.spec.feature.AssociationHandle.SerializationHandle;
import org.apache.causeway.core.metamodel.spec.feature.OneToManyAssociation;

import lombok.NonNull;
import lombok.val;

/**
 * Disables a synthetic navigation action when its associated collection has no navigable rows.
 */
public class DisabledFacetForEmptyParentedCollectionNavigation
        extends DisabledFacetAbstract {

    public static final String REASON = "No items to navigate to.";

    private final @NonNull OneToManyAssociation collection;

    public DisabledFacetForEmptyParentedCollectionNavigation(
            final @NonNull OneToManyAssociation collection,
            final @NonNull org.apache.causeway.core.metamodel.facetapi.FacetHolder holder) {
        super(Where.ANYWHERE, VetoReason.explicit(REASON), holder);
        this.collection = collection;
    }

    @Override
    public Optional<VetoReason> disables(final UsabilityContext ic) {
        val target = ic.target();
        if (ManagedObjects.isNullOrUnspecifiedOrEmpty(target)) {
            return Optional.empty();
        }
        val collectionAdapter = new SerializationHandle(target, collection, ic.initiatedBy()).get();
        val hasItems = CollectionFacet.streamAdapters(collectionAdapter)
                .findAny()
                .isPresent();
        return hasItems
                ? Optional.empty()
                : Optional.of(VetoReason.explicit(REASON));
    }

}
