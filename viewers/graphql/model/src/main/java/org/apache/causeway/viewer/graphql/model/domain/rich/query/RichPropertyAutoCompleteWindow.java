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
package org.apache.causeway.viewer.graphql.model.domain.rich.query;

import java.util.List;

import graphql.schema.DataFetchingEnvironment;

import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.feature.OneToOneAssociation;
import org.apache.causeway.viewer.graphql.model.context.Context;
import org.apache.causeway.viewer.graphql.model.domain.SchemaType;
import org.apache.causeway.viewer.graphql.model.domain.TypeNames;
import org.apache.causeway.viewer.graphql.model.domain.common.interactors.MemberInteractor;

final class RichPropertyAutoCompleteWindow extends RichAutoCompleteWindow {

    private final MemberInteractor<OneToOneAssociation> memberInteractor;

    RichPropertyAutoCompleteWindow(
            final MemberInteractor<OneToOneAssociation> memberInteractor,
            final Context context) {
        super(
                context,
                TypeNames.propertyAutocompleteWindowTypeNameFor(
                        memberInteractor.getObjectSpecification(),
                        memberInteractor.getObjectMember(),
                        memberInteractor.getSchemaType()),
                context.typeMapper.outputTypeFor(
                        memberInteractor.getObjectMember().getElementType(), SchemaType.RICH),
                builder -> { });
        this.memberInteractor = memberInteractor;
    }

    @Override
    protected List<Object> autocompleteItems(final DataFetchingEnvironment environment) {
        // enforce member-level visibility (CWE-863): a member hidden from the current user
        // must not leak via the autoCompleteWindow resolver either; throws HiddenException when vetoed.
        var association = memberInteractor.getObjectMember();
        return association.getSpecialization().fold(
                prop -> RichMemberAccess.lookupVisibleSource(environment, prop, context)
                    .map(handle->handle.getAutoComplete(
                            environment.<String>getArgument(SEARCH_ARGUMENT),
                            veto->{/*unexpected code reach*/}))
                    .map(can->can.stream().map(ManagedObject::getPojo).toList())
                    .orElseGet(List::of),
                coll -> List.of());
    }
}
