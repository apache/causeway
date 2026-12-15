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
package org.apache.causeway.viewer.restfulobjects.viewer.resources;

import org.apache.causeway.commons.internal.base._Strings;
import org.apache.causeway.core.metamodel.interactions.managed.PropertyAccessHandler;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.feature.MixedIn;
import org.apache.causeway.core.metamodel.spec.feature.OneToOneAssociation;
import org.apache.causeway.viewer.restfulobjects.applib.JsonRepresentation;
import org.apache.causeway.viewer.restfulobjects.rendering.context.ResourceContext;

/**
 * Helper that encapsulates the logic for updating an
 * {@link ManagedObject}'s with the
 * values of a {@link org.apache.causeway.viewer.restfulobjects.applib.JsonRepresentation}.
 *
 * <p> Used in persist or multi-property update
 */
public record ObjectAdapterUpdateHelper(
        ResourceContext resourceContext,
        ManagedObject mo) {

    boolean copyOverProperties(
            final JsonRepresentation propertiesMap) {
        return mo.objSpec().streamProperties(MixedIn.EXCLUDED)
            .map(prop->checkAccess(prop, propertiesMap))
            .reduce(Boolean.TRUE, Boolean::logicalAnd);
    }

    // -- HELPER

    private ManagedObject valueAdapter(final OneToOneAssociation prop, final JsonRepresentation propertyRepr) {
        return new JsonParserHelper(resourceContext, prop.getElementType())
                .objectAdapterFor(propertyRepr);
    }

    private boolean checkAccess(
            final OneToOneAssociation prop,
            final JsonRepresentation propertiesMap) {

        final boolean OK = true;

        final var handler = new PropertyAccessHandler(mo, prop, resourceContext.interactionInitiatedBy(), resourceContext.where());
        final var propertyRepr = propertiesMap.getRepresentation(handler.prop().getId());

        // value has been provided
        if (handler.visibility().isVetoed())
            // silently ignore; don't want to acknowledge the
            // existence of this property to the caller
            return OK;

        if(propertyRepr == null) {
            // no value provided
            if(handler.usability().isVetoed())
                // cannot be provided anyway, so not a problem
                return OK;
            if (!handler.prop().isMandatory())
                // optional, so also not a problem
                return OK;

            // otherwise, is an error.
            final String template = _Strings.nonEmpty(propertiesMap.getString("x-ro-invalidReason"))
                    .map(s->s + "; %s")
                    .orElse("Mandatory field(s) missing: %s");
            propertiesMap.mapPutString("x-ro-invalidReason", template.formatted(handler.prop().getFriendlyName(mo)));
            return false;
        }

        if (handler.usability().isVetoed()) {
            // not allowed to update
            propertyRepr.mapPutString("invalidReason", handler.usability().reasonAsString().orElse(null));
            return false;
        }

        // ok, we have a value, and the property is not invisible, and is not disabled
        final ManagedObject valueAdapter;
        try {
            valueAdapter = valueAdapter(handler.prop(), propertyRepr);
        } catch(IllegalArgumentException ex) {
            propertyRepr.mapPutString("invalidReason", ex.getMessage());
            return false;
        }

        try {
            handler.validateAndSet(valueAdapter, veto->
                propertyRepr.mapPutString("invalidReason", veto.reasonAsString().orElse(null)));
            return true;
        } catch(IllegalArgumentException ex) {
            propertyRepr.mapPutString("invalidReason", ex.getMessage());
            return false;
        }
    }

}
