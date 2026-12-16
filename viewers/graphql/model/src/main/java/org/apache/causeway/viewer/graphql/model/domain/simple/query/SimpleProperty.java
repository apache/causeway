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
package org.apache.causeway.viewer.graphql.model.domain.simple.query;

import graphql.schema.DataFetchingEnvironment;
import graphql.schema.FieldCoordinates;
import graphql.schema.GraphQLFieldDefinition;
import graphql.schema.GraphQLObjectType;
import graphql.schema.GraphQLOutputType;

import static graphql.schema.GraphQLFieldDefinition.newFieldDefinition;
import static graphql.schema.GraphQLObjectType.newObject;

import org.apache.causeway.applib.annotation.Where;
import org.apache.causeway.applib.value.Blob;
import org.apache.causeway.applib.value.Clob;
import org.apache.causeway.core.config.CausewayConfiguration;
import org.apache.causeway.core.metamodel.consent.InteractionInitiatedBy;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.ObjectSpecification;
import org.apache.causeway.core.metamodel.spec.feature.AssociationHandle.PropertyHandle;
import org.apache.causeway.core.metamodel.spec.feature.OneToOneAssociation;
import org.apache.causeway.viewer.graphql.model.context.Context;
import org.apache.causeway.viewer.graphql.model.domain.Element;
import org.apache.causeway.viewer.graphql.model.domain.Parent;
import org.apache.causeway.viewer.graphql.model.domain.SchemaType;
import org.apache.causeway.viewer.graphql.model.domain.TypeNames;
import org.apache.causeway.viewer.graphql.model.domain.common.interactors.MemberInteractor;
import org.apache.causeway.viewer.graphql.model.domain.common.interactors.ObjectInteractor;
import org.apache.causeway.viewer.graphql.model.exceptions.HiddenException;
import org.apache.causeway.viewer.graphql.model.fetcher.BookmarkedPojo;

import lombok.Getter;

public class SimpleProperty
        extends Element
        implements MemberInteractor<OneToOneAssociation>, Parent {

    @Getter final ObjectInteractor objectInteractor;
    @Getter private final OneToOneAssociation objectMember;

    /**
     * Only populated if there are child fields.
     */
    final GraphQLObjectType gqlObjectType;
    String getTypeName() {
        return gqlObjectType != null ? gqlObjectType.getName() : null;
    }

    final SimplePropertyLobName lobName;
    final SimplePropertyLobMimeType lobMimeType;
    final SimplePropertyLobBytes lobBytes;
    final SimplePropertyLobChars lobChars;

    public SimpleProperty(
            final ObjectInteractor objectInteractor,
            final OneToOneAssociation otoa,
            final Context context) {

        super(context);
        this.objectInteractor = objectInteractor;
        this.objectMember = otoa;

        final GraphQLOutputType gqlOutputType;
        if (isBlobOrClob(otoa)) {
            var glqObjectTypeBuilder = newObject()
                    .name(TypeNames.memberTypeNameFor(objectInteractor.getObjectSpecification(), otoa, objectInteractor.getSchemaType()))
                    .description(otoa.getCanonicalDescription().orElse(otoa.getCanonicalFriendlyName()))
                    ;

            addChildFieldFor(glqObjectTypeBuilder, lobName = new SimplePropertyLobName(this, context));
            addChildFieldFor(glqObjectTypeBuilder, lobMimeType = new SimplePropertyLobMimeType(this, context));

            if(isBlob(getObjectMember())) {
                if (isValueContentEnabled(context)) {
                    addChildFieldFor(glqObjectTypeBuilder, lobBytes = new SimplePropertyLobBytes(this, context));
                } else {
                    lobBytes = null;
                }
                lobChars = null;
            } else {
                if (isValueContentEnabled(context)) {
                    addChildFieldFor(glqObjectTypeBuilder, lobChars = new SimplePropertyLobChars(this, context));
                } else {
                    lobChars = null;
                }
                lobBytes = null;
            }

            gqlOutputType = gqlObjectType = glqObjectTypeBuilder.build();
        } else {
            gqlObjectType = null;
            gqlOutputType = outputType(objectInteractor, otoa, context);
            lobName = null;
            lobMimeType = null;
            lobBytes = null;
            lobChars = null;
        }

        if (gqlOutputType != null) {
            var fieldBuilder = newFieldDefinition()
                    .name(otoa.asciiId())
                    .type(gqlOutputType);
            setField(fieldBuilder.build());
        } else {
            setField(null);
        }
    }

    private static GraphQLOutputType outputType(
            final ObjectInteractor objectInteractor,
            final OneToOneAssociation otoa,
            final Context context) {

        if(isBlobOrClob(otoa)) {
            var typeName = TypeNames.propertyLobTypeNameFor(objectInteractor.getObjectSpecification(), otoa, objectInteractor.getSchemaType());
            return newObject()
                    .name(typeName)
                    .build();
        } else
			return context.typeMapper.outputTypeFor(otoa, objectInteractor.getSchemaType());
    }

    static <T extends Element> void addChildFieldFor(
            final GraphQLObjectType.Builder glqObjectTypeBuilder,
            final T hasField) {
        GraphQLFieldDefinition childField = hasField.getField();
        if (childField != null) {
            glqObjectTypeBuilder.field(childField);
        }
    }

    @Override
    protected void addDataFetchersForChildren() {
        if(lobName != null) {
            lobName.addDataFetcher(this);
        }
        if(lobMimeType != null) {
            lobMimeType.addDataFetcher(this);
        }
        if(lobBytes != null) {
            lobBytes.addDataFetcher(this);
        }
        if(lobChars != null) {
            lobChars.addDataFetcher(this);
        }
    }

    @Override
    protected Object fetchData(final DataFetchingEnvironment dataFetchingEnvironment) {

    	var prop = getObjectMember();

        var sourcePojo = BookmarkedPojo.sourceFrom(dataFetchingEnvironment);

        var sourcePojoClass = sourcePojo.getClass();
        var objectSpecification = context.specificationLoader.loadSpecification(sourcePojoClass);
        if (objectSpecification == null)
			// not expected
            return null;

        var propHandle = new PropertyHandle(
                ManagedObject.adaptSingular(objectSpecification, sourcePojo),
                prop, InteractionInitiatedBy.USER, Where.ANYWHERE);

        var visibleConsent = propHandle.visibility();
        if (visibleConsent.isVetoed())
			throw new HiddenException(prop.getFeatureIdentifier());

        if(isBlobOrClob(prop))
			return BookmarkedPojo.sourceFrom(dataFetchingEnvironment, context);

        return propHandle.get(veto->{/*unexpected code reach*/})
                .map(ManagedObject::getPojo)
                .orElse(null);
    }

    private static boolean isValueContentEnabled(final Context context) {
        return context.causewayConfiguration.viewer().graphql().resources().effectiveValueContentResponseType()
                != CausewayConfiguration.Viewer.Graphql.ResponseType.FORBIDDEN;
    }

    private static boolean isBlobOrClob(final OneToOneAssociation otota) {
        return isBlob(otota) || isClob(otota);
    }

    private static boolean isBlob(final OneToOneAssociation otoa) {
        return otoa.getElementType().correspondingClass() == Blob.class;
    }

    private static boolean isClob(final OneToOneAssociation otoa) {
        return otoa.getElementType().correspondingClass() == Clob.class;
    }

    @Override
    public ObjectSpecification getObjectSpecification() {
        return objectInteractor.getObjectSpecification();
    }

    @Override
    public SchemaType getSchemaType() {
        return objectInteractor.getSchemaType();
    }

    @Override
	public final FieldCoordinates coordinatesFor(final GraphQLFieldDefinition field) {
        if (gqlObjectType == null)
			throw new IllegalStateException(
                    String.format("GQL Object Type for '%s' not yet built", getTypeName()));
        return FieldCoordinates.coordinates(gqlObjectType, field);
    }

    @Override
	public final FieldCoordinates coordinatesFor(final String fieldName) {
        if (gqlObjectType == null)
			throw new IllegalStateException(
                    String.format("GQL Object Type for '%s' not yet built", getTypeName()));
        return FieldCoordinates.coordinates(gqlObjectType, fieldName);
    }

}
