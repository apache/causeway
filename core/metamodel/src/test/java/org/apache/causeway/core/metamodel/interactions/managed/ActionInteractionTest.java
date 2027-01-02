/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.causeway.core.metamodel.interactions.managed;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.apache.causeway.applib.annotation.Where;
import org.apache.causeway.commons.collections.Can;
import org.apache.causeway.core.metamodel.consent.Consent;
import org.apache.causeway.core.metamodel.consent.Consent.Veto;
import org.apache.causeway.core.metamodel.consent.InteractionInitiatedBy;
import org.apache.causeway.core.metamodel.facets.object.value.ValueFacet;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.object.PackedManagedObject;
import org.apache.causeway.core.metamodel.spec.ObjectSpecification;
import org.apache.causeway.core.metamodel.spec.feature.MixedIn;
import org.apache.causeway.core.metamodel.spec.feature.ObjectAction;
import org.apache.causeway.core.metamodel.spec.feature.OneToOneAssociation;

/**
 * SECURITY (CAUSEWAY-4086): composite-value binding must respect the member-level
 * visibility of the property: value types have no type-level veto (always visible),
 * but a hidden property must not disclose its value through the composite-value
 * mixin actions.
 */
class ActionInteractionTest {

    private static final String MEMBER_ID = "name_default";

    // note: ManagedObject is sealed and its implementations are package-private;
    // use the public PackedManagedObject record as a lightweight stand-in
    private final ObjectSpecification ownerSpec = singularSpec();
    private final ObjectSpecification elementTypeSpec = singularSpec();
    private final ValueFacet<?> valueFacet = mock(ValueFacet.class);
    private final OneToOneAssociation property = mock(OneToOneAssociation.class);
    private final ManagedProperty managedProperty = ManagedProperty.of(
            new PackedManagedObject(ownerSpec, Can.empty()),
            property,
            Where.OBJECT_FORMS);

    private ObjectSpecification singularSpec() {
        // note: PackedManagedObject's constructor asserts isSingular(), so the
        // stub must be in place before any PackedManagedObject is instantiated
        var spec = mock(ObjectSpecification.class);
        when(spec.isSingular()).thenReturn(true);
        return spec;
    }

    ActionInteractionTest() {
        when(property.getElementType()).thenReturn(elementTypeSpec);
        when(elementTypeSpec.isValue()).thenReturn(true);
        when(elementTypeSpec.valueFacet()).thenReturn(Optional.of(valueFacet));
        when(valueFacet.isCompositeValueType()).thenReturn(true);
        // the collision guard: no conventional action exists for this memberId
        when(ownerSpec.getAction(MEMBER_ID, MixedIn.INCLUDED)).thenReturn(Optional.empty());
        when(ownerSpec.getAction(MEMBER_ID)).thenReturn(Optional.empty());
    }

    @Test void startAsBoundToProperty_hiddenProperty_doesNotDiscloseValue() {
        // given: a composite-value-type property, hidden for the user
        var visibilityVeto = new Veto("hidden");
        when(property.isVisible(managedProperty.getOwner(), InteractionInitiatedBy.USER, Where.OBJECT_FORMS))
            .thenReturn(visibilityVeto);

        // when
        var interaction = ActionInteraction.startAsBoundToProperty(
                managedProperty, MEMBER_ID, Where.OBJECT_FORMS);

        // then: not found; the property value is not read, and no mixin action is resolved
        assertTrue(interaction.getManagedAction().isEmpty());
        assertTrue(interaction.railway().isVeto());
        verify(property, never()).get(any());
        verify(valueFacet, never()).selectCompositeValueMixinForProperty(any());
    }

    @Test void startAsBoundToProperty_visibleProperty_bindsMixinActionToValue() {
        // given: a composite-value-type property, visible to the user
        when(property.isVisible(managedProperty.getOwner(), InteractionInitiatedBy.USER, Where.OBJECT_FORMS))
            .thenReturn(Consent.Allow.DEFAULT);
        var compositeValue = new PackedManagedObject(
                elementTypeSpec,
                Can.of(new PackedManagedObject(elementTypeSpec, Can.empty())));
        when(property.get(any())).thenReturn(compositeValue);
        var mixinAction = mock(ObjectAction.class);
        when(valueFacet.selectCompositeValueMixinForProperty(managedProperty))
            .thenReturn(Optional.of(mixinAction));

        // when
        var interaction = ActionInteraction.startAsBoundToProperty(
                managedProperty, MEMBER_ID, Where.OBJECT_FORMS);

        // then: the mixin action interaction is bound to the property value
        var managedAction = interaction.getManagedAction().orElseThrow();
        assertSame(compositeValue, managedAction.getOwner());
        verify(property).get(any());
        verify(valueFacet).selectCompositeValueMixinForProperty(managedProperty);
    }

}