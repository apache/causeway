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

import org.apache.causeway.core.hull.MemberAccess;
import org.apache.causeway.core.hull.MemberAccessContext;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.feature.MemberHandle.ActionHandle;
import org.apache.causeway.core.metamodel.spec.feature.MemberHandle.CollectionHandle;
import org.apache.causeway.core.metamodel.spec.feature.MemberHandle.PropertyHandle;
import org.apache.causeway.core.metamodel.spec.feature.ObjectAction;
import org.apache.causeway.core.metamodel.spec.feature.OneToManyAssociation;
import org.apache.causeway.core.metamodel.spec.feature.OneToOneAssociation;
import org.apache.causeway.viewer.graphql.model.context.Context;
import org.apache.causeway.viewer.graphql.model.exceptions.HiddenException;
import org.apache.causeway.viewer.graphql.model.fetcher.BookmarkedPojo;

import lombok.experimental.UtilityClass;

/**
 * Resolves the (managed) source object of a rich-schema read resolver, after
 * enforcing the framework's visibility/authorization consent for the member
 * being read (CWE-863).
 *
 * <p>
 * The consent check itself is delegated to the hull's {@link MemberAccess},
 * evaluated in a {@link MemberAccessContext} (CAUSEWAY-4086); this class remains
 * responsible for the GraphQL-specific source lookup and for mapping a veto to
 * a {@link HiddenException}.
 * </p>
 *
 * <p>
 * Shared by collection, property and Blob/Clob read resolvers so that a member
 * the {@code Authorizor} (or an imperative {@code hideXxx()}) would hide can
 * never be read.
 * </p>
 */
@UtilityClass
class RichMemberAccess {

    Optional<PropertyHandle> lookupVisibleSource(
            final DataFetchingEnvironment environment,
            final OneToOneAssociation prop,
            final Context context) {

        var accessContext = MemberAccessContext.forUser();
        return lookupSource(environment, context)
                .map(mo->new PropertyHandle(mo, prop, accessContext.initiatedBy(), accessContext.where()))
                .filter(propHandle->{
                    var memberAccess = new MemberAccess(propHandle.mo(), propHandle.prop(), accessContext);
                    if (memberAccess.visibility().isVetoed())
                        throw new HiddenException(prop.getFeatureIdentifier());
                    return true;
                });
    }

    Optional<CollectionHandle> lookupVisibleSource(
            final DataFetchingEnvironment environment,
            final OneToManyAssociation coll,
            final Context context) {

        var accessContext = MemberAccessContext.forUser();
        return lookupSource(environment, context)
                .map(mo->new CollectionHandle(mo, coll, accessContext.initiatedBy(), accessContext.where()))
                .filter(collHandle->{
                    var memberAccess = new MemberAccess(collHandle.mo(), collHandle.coll(), accessContext);
                    if (memberAccess.visibility().isVetoed())
                        throw new HiddenException(coll.getFeatureIdentifier());
                    return true;
                });
    }

    Optional<ActionHandle> lookupVisibleSource(
            final DataFetchingEnvironment environment,
            final ObjectAction act,
            final Context context) {

        var accessContext = MemberAccessContext.forUser();
        return lookupSource(environment, context)
                .map(mo->new ActionHandle(mo, act, accessContext.initiatedBy(), accessContext.where()))
                .filter(actHandle->{
                    var memberAccess = new MemberAccess(actHandle.mo(), actHandle.act(), accessContext);
                    if (memberAccess.visibility().isVetoed())
                        throw new HiddenException(act.getFeatureIdentifier());
                    return true;
                });
    }

    // -- HELPER

    private Optional<ManagedObject> lookupSource(
            final DataFetchingEnvironment environment,
            final Context context) {

        var sourcePojo = BookmarkedPojo.sourceFrom(environment);
        var objectSpecification = context.specificationLoader.loadSpecification(sourcePojo.getClass());
        if (objectSpecification == null)
            return Optional.empty();

        var mo = ManagedObject.adaptSingular(objectSpecification, sourcePojo);
        return Optional.of(mo);
    }
}
