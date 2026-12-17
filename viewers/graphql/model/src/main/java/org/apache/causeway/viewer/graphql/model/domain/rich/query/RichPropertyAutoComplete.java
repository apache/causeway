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

import graphql.schema.DataFetchingEnvironment;
import graphql.schema.GraphQLArgument;
import graphql.schema.GraphQLList;

import static graphql.schema.GraphQLFieldDefinition.newFieldDefinition;
import static graphql.schema.GraphQLNonNull.nonNull;

import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.feature.OneToOneAssociation;
import org.apache.causeway.viewer.graphql.model.context.Context;
import org.apache.causeway.viewer.graphql.model.domain.Element;
import org.apache.causeway.viewer.graphql.model.domain.SchemaType;
import org.apache.causeway.viewer.graphql.model.domain.common.interactors.MemberInteractor;

public class RichPropertyAutoComplete extends Element {

    private static final String SEARCH_PARAM_NAME = "search";

    private final MemberInteractor<OneToOneAssociation> memberInteractor;

    public RichPropertyAutoComplete(
            final MemberInteractor<OneToOneAssociation> memberInteractor,
            final Context context) {
        super(context);
        this.memberInteractor = memberInteractor;

        var prop = memberInteractor.getObjectMember();
        if (prop.hasAutoComplete()) {
            var elementType = prop.getElementType();
            var fieldBuilder = newFieldDefinition()
                    .name("autoComplete")
                    .type(GraphQLList.list(context.typeMapper.outputTypeFor(elementType, SchemaType.RICH)));
            fieldBuilder.argument(GraphQLArgument.newArgument()
                            .name(SEARCH_PARAM_NAME)
                            .type(nonNull(context.typeMapper.outputTypeFor(String.class))))
                    .build();
            setField(fieldBuilder.build());
        } else {
            setField(null);
        }
    }

    @Override
    protected Object fetchData(final DataFetchingEnvironment dataFetchingEnvironment) {
        // enforce member-level visibility (CWE-863): a member hidden from the current user
        // must not leak via the autoComplete resolver either; throws HiddenException when vetoed.
        return RichMemberAccess.lookupVisibleSource(dataFetchingEnvironment, memberInteractor.getObjectMember(), context)
                .map(handle->handle.getAutoComplete(
                        dataFetchingEnvironment.<String>getArgument(SEARCH_PARAM_NAME),
                        veto->{/*unexpected code reach*/}))
                .map(can->can.stream().map(ManagedObject::getPojo).toList())
                .orElse(null);
    }

}
