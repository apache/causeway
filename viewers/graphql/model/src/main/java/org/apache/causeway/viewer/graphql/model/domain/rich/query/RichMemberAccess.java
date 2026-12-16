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
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package org.apache.causeway.viewer.graphql.model.domain.rich.query;

import java.util.Optional;

import graphql.schema.DataFetchingEnvironment;

import org.apache.causeway.applib.annotation.Where;
import org.apache.causeway.core.metamodel.consent.InteractionInitiatedBy;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.feature.AssociationHandle;
import org.apache.causeway.core.metamodel.spec.feature.AssociationHandle.CollectionHandle;
import org.apache.causeway.core.metamodel.spec.feature.AssociationHandle.PropertyHandle;
import org.apache.causeway.core.metamodel.spec.feature.ObjectAssociation;
import org.apache.causeway.core.metamodel.spec.feature.OneToManyAssociation;
import org.apache.causeway.core.metamodel.spec.feature.OneToOneAssociation;
import org.apache.causeway.viewer.graphql.model.context.Context;
import org.apache.causeway.viewer.graphql.model.exceptions.HiddenException;
import org.apache.causeway.viewer.graphql.model.fetcher.BookmarkedPojo;

import lombok.experimental.UtilityClass;

/**
 * Resolves the (managed) source object of a rich-schema read resolver, after
 * enforcing the framework's {@code isVisible()} visibility/authorization
 * consent for the member being read (CWE-863).
 *
 * <p>
 * Shared by collection, property and Blob/Clob read resolvers so that a member
 * the {@code Authorizor} (or an imperative {@code hideXxx()}) would hide can
 * never be read.
 * </p>
 */
@UtilityClass
class RichMemberAccess {

    Optional<AssociationHandle> lookupVisibleSource(
            final DataFetchingEnvironment environment,
            final ObjectAssociation association,
            final Context context) {

        var sourcePojo = BookmarkedPojo.sourceFrom(environment);
        var objectSpecification = context.specificationLoader.loadSpecification(sourcePojo.getClass());
        if (objectSpecification == null)
            return Optional.empty();

        var mo = ManagedObject.adaptSingular(objectSpecification, sourcePojo);
        var associationHandle = switch (association) {
            case OneToOneAssociation prop -> new PropertyHandle(mo, prop, InteractionInitiatedBy.USER, Where.ANYWHERE);
            case OneToManyAssociation prop -> new CollectionHandle(mo, prop, InteractionInitiatedBy.USER, Where.ANYWHERE);
            default ->throw new IllegalArgumentException("Unexpected value: " + association);
        };

        var visibleConsent = associationHandle.visibility();
        if (visibleConsent.isVetoed())
            throw new HiddenException(association.getFeatureIdentifier());
        return Optional.of(associationHandle);
    }

}
