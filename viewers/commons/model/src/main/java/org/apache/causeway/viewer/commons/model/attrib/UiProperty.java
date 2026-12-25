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
package org.apache.causeway.viewer.commons.model.attrib;

import java.util.Optional;

import org.apache.causeway.commons.collections.Can;
import org.apache.causeway.core.hull.MemberAccess;
import org.apache.causeway.core.hull.MemberAccessContext;
import org.apache.causeway.core.metamodel.interactions.managed.InteractionVeto;
import org.apache.causeway.core.metamodel.interactions.managed.ManagedProperty;
import org.apache.causeway.core.metamodel.interactions.managed.PropertyNegotiationModel;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.feature.OneToOneAssociation;

/**
 * Represents a field of a domain object.
 * <p>
 * A property is always singular (never plural).
 * {@link UiAttribute#isSingular} and {@link UiAttribute#isPlural}
 * @See UiParameter
 * @see UiAttribute
 */
public interface UiProperty extends UiAttribute {

    /** prop meta model */
    @Override
    OneToOneAssociation getMetaModel();

    // -- PENDING PROPERTY VALUE MODEL

    PropertyNegotiationModel getPendingPropertyModel();

    /**
     * The editing state of this property's pending value, as a viewer-owned abstraction.
     * <p>
     *     (CAUSEWAY-4086) This is the seam that viewers migrate onto, replacing direct use of
     *     the metamodel-internal editing-state model.  It initially delegates to the legacy
     *     model; it will later be backed by the hull's {@code MemberAccess}.
     * </p>
     */
    default ValueNegotiation getValueNegotiation() {
        return new ValueNegotiationLegacyAdapter(getPendingPropertyModel());
    }

    default ManagedProperty getManagedProperty() {
        return getPendingPropertyModel().getManagedProperty();
    }

    // -- SHORTCUTS

    @Override
    default String getIdentifier() {
        return getMetaModel().getFeatureIdentifier().memberLogicalName();
    }

    @Override
    default String getCssClass() {
        return getMetaModel().getCssClass("causeway-");
    }

    @Override
    default int getAutoCompleteMinLength() {
        return hasAutoComplete() ? getMetaModel().getAutoCompleteMinLength() : 0;
    }

    @Override
    default boolean hasChoices() {
        return getMetaModel().hasChoices();
    }

    @Override
    default boolean hasAutoComplete() {
        return getMetaModel().hasAutoComplete();
    }

    // SECURITY (CAUSEWAY-4086, C2/S4): the consent check is fused with the access
    // via the hull checked operations - a member the user may not see discloses no
    // default, choices or autocomplete (was: MemberHandle.Unsafe, gated elsewhere).
    // The standard user context; a location-specific hiding (eg hidden in object
    // forms only) remains governed by the rendering-context gate (whetherHidden()).

    @Override
    default ManagedObject getDefault() {
        return new MemberAccess(getOwner(), getMetaModel(), MemberAccessContext.forUser())
                .defaultValue()
                .orElse(null);
    }

    @Override
    default Can<ManagedObject> getChoices() {
        return new MemberAccess(getOwner(), getMetaModel(), MemberAccessContext.forUser())
                .choices();
    }

    @Override
    default Can<ManagedObject> getAutoComplete(final String searchArg) {
        // defensive: a property without an autocomplete facet yields an empty Can
        return new MemberAccess(getOwner(), getMetaModel(), MemberAccessContext.forUser())
                .autoComplete(searchArg);
    }

    @Override
    default boolean whetherHidden() {
        return getPendingPropertyModel().whetherHidden();
    }

    @Override
    default Optional<InteractionVeto> disabledReason() {
        return getPendingPropertyModel().disabledReason();
    }

}
