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

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.*;

import org.apache.causeway.applib.annotation.Where;
import org.apache.causeway.commons.collections.Can;
import org.apache.causeway.core.metamodel.consent.Consent;
import org.apache.causeway.core.metamodel.consent.Consent.Veto;
import org.apache.causeway.core.metamodel.consent.InteractionInitiatedBy;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.object.PackedManagedObject;
import org.apache.causeway.core.metamodel.spec.ObjectSpecification;
import org.apache.causeway.core.metamodel.spec.feature.OneToOneAssociation;

/**
 * SECURITY (CAUSEWAY-4086): {@link ManagedProperty#modifyProperty} gates on the
 * member visibility, then validity, and only then performs the write; a hidden
 * property is not writable.  Usability is deliberately not gated (see the
 * modifyProperty javadoc); that is pinned here as well, so that adopting the
 * hull write() usability gate later is a deliberate change.
 */
class ManagedPropertyTest {

    // note: ManagedObject is sealed and its implementations are package-private;
    // use the public PackedManagedObject record as a lightweight stand-in
    private final ObjectSpecification objSpec = mock(ObjectSpecification.class);
    private final ManagedObject owner = newManagedObject();
    private final OneToOneAssociation property = mock(OneToOneAssociation.class);
    private final ManagedProperty managedProperty =
            ManagedProperty.of(owner, property, Where.OBJECT_FORMS);

    private ManagedObject newManagedObject() {
        when(objSpec.isSingular()).thenReturn(true);
        return new PackedManagedObject(objSpec, Can.empty());
    }

    @Test void modifyProperty_hiddenProperty_isRejectedWithoutWrite() {
        // given: the property is hidden for the user
        var visibilityVeto = new Veto("hidden");
        when(property.isVisible(owner, InteractionInitiatedBy.USER, Where.OBJECT_FORMS))
            .thenReturn(visibilityVeto);

        // when
        var result = managedProperty.modifyProperty(null);

        // then: rejected as hidden; neither usability nor validity nor the write is evaluated
        assertTrue(result.isPresent());
        assertEquals(InteractionVeto.VetoType.HIDDEN, result.get().vetoType());
        assertSame(visibilityVeto, result.get().vetoConsent());
        verify(property, never()).isUsable(any(), any(), any());
        verify(property, never()).isAssociationValid(any(), any(), any());
        verify(property, never()).set(any(), any());
        assertSame(owner, managedProperty.getOwner());
    }

    @Test void modifyProperty_usabilityVetoedProperty_isNotGated_writeProceeds() {
        // given: the property is visible but not usable (read-only)
        var newValue = newManagedObject();
        var updatedOwner = newManagedObject();
        when(property.isVisible(owner, InteractionInitiatedBy.USER, Where.OBJECT_FORMS))
            .thenReturn(Consent.Allow.DEFAULT);
        var usabilityVeto = new Veto("read-only");
        when(property.isUsable(owner, InteractionInitiatedBy.USER, Where.OBJECT_FORMS))
            .thenReturn(usabilityVeto);
        when(property.isAssociationValid(owner, newValue, InteractionInitiatedBy.USER))
            .thenReturn(Consent.Allow.DEFAULT);
        when(property.set(any(), same(newValue))).thenReturn(updatedOwner);

        // when
        var result = managedProperty.modifyProperty(newValue);

        // then: the write proceeds - usability is deliberately not gated here,
        // the viewers enforce it (see the modifyProperty javadoc)
        assertTrue(result.isEmpty());
        verify(property).set(any(), same(newValue));
        assertSame(updatedOwner, managedProperty.getOwner());
    }

    @Test void modifyProperty_invalidValue_isRejectedWithoutWrite() {
        // given: the property is visible and usable, but the proposed value is invalid
        var newValue = newManagedObject();
        when(property.isVisible(owner, InteractionInitiatedBy.USER, Where.OBJECT_FORMS))
            .thenReturn(Consent.Allow.DEFAULT);
        when(property.isUsable(owner, InteractionInitiatedBy.USER, Where.OBJECT_FORMS))
            .thenReturn(Consent.Allow.DEFAULT);
        var validityVeto = new Veto("invalid value");
        when(property.isAssociationValid(owner, newValue, InteractionInitiatedBy.USER))
            .thenReturn(validityVeto);

        // when
        var result = managedProperty.modifyProperty(newValue);

        // then: rejected as invalid; the write is not performed
        assertTrue(result.isPresent());
        assertEquals(InteractionVeto.VetoType.INVALID, result.get().vetoType());
        verify(property, never()).set(any(), any());
        assertSame(owner, managedProperty.getOwner());
    }

    @Test void modifyProperty_visibleUsableValidProperty_writesAndUpdatesOwner() {
        // given: the property is visible and usable, and the proposed value is valid
        var newValue = newManagedObject();
        var updatedOwner = newManagedObject();
        when(property.isVisible(owner, InteractionInitiatedBy.USER, Where.OBJECT_FORMS))
            .thenReturn(Consent.Allow.DEFAULT);
        when(property.isUsable(owner, InteractionInitiatedBy.USER, Where.OBJECT_FORMS))
            .thenReturn(Consent.Allow.DEFAULT);
        when(property.isAssociationValid(owner, newValue, InteractionInitiatedBy.USER))
            .thenReturn(Consent.Allow.DEFAULT);
        when(property.set(any(), same(newValue))).thenReturn(updatedOwner);

        // when
        var result = managedProperty.modifyProperty(newValue);

        // then: written, and the owner is updated
        assertTrue(result.isEmpty());
        verify(property).set(any(), same(newValue));
        assertSame(updatedOwner, managedProperty.getOwner());
    }

}