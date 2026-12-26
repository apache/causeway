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

import org.jspecify.annotations.NonNull;

import org.apache.causeway.commons.collections.Can;
import org.apache.causeway.core.metamodel.consent.InteractionInitiatedBy;
import org.apache.causeway.core.metamodel.interactions.managed.ActionInteractionHead;
import org.apache.causeway.core.metamodel.interactions.managed.InteractionVeto;
import org.apache.causeway.core.metamodel.interactions.managed.ParameterNegotiationModel;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.ObjectSpecification;
import org.apache.causeway.core.metamodel.spec.feature.MemberHandle;
import org.apache.causeway.core.metamodel.spec.feature.ObjectActionParameter;
import org.apache.causeway.core.metamodel.util.Facets;

@FunctionalInterface
public interface HasUiParameter extends UiParameter {

    UiParameter getUiParameter();

    @Override
    default ObjectActionParameter getMetaModel() {
        return getUiParameter().getMetaModel();
    }

    @Override
    default ManagedObject getOwner() {
        return getUiParameter().getOwner();
    }

    @Override
    default @NonNull ManagedObject getValue() {
        return getUiParameter().getValue();
    }

    @Override
    default void setValue(final ManagedObject paramValue) {
        getUiParameter().setValue(paramValue);
    }

    @Override
    default ParameterNegotiationModel getParameterNegotiationModel() {
        return getUiParameter().getParameterNegotiationModel();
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

    // SECURITY (CAUSEWAY-4086, C2/S4): mirrors UiParameter - the parameter's own
    // visibility consent is fused with the access, so the check cannot drift from
    // it; a hidden parameter discloses no default, choices or autocomplete.

    @Override
    default ManagedObject getDefault() {
        return getParameterNegotiationModel().getVisibilityConsent(getParameterIndex()).isVetoed()
                ? null
                : MemberHandle.Unsafe.getDefault(getParameterNegotiationModel(), getMetaModel(), InteractionInitiatedBy.USER);
    }

    @Override
    default Can<ManagedObject> getChoices() {
        return getParameterNegotiationModel().getVisibilityConsent(getParameterIndex()).isVetoed()
                ? Can.empty()
                : MemberHandle.Unsafe.getChoices(getParameterNegotiationModel(), getMetaModel(), InteractionInitiatedBy.USER);
    }

    @Override
    default Can<ManagedObject> getAutoComplete(final String searchArg) {
        return getParameterNegotiationModel().getVisibilityConsent(getParameterIndex()).isVetoed()
                ? Can.empty()
                : MemberHandle.Unsafe.getAutoComplete(getParameterNegotiationModel(), getMetaModel(), InteractionInitiatedBy.USER, searchArg);
    }

    @Override
    default String getFriendlyName() {
        return getMetaModel().getFriendlyName(this::getOwner);
    }

    @Override
    default Optional<String> getDescribedAs() {
        return getMetaModel().getDescription(this::getOwner);
    }

    @Override
    default String getFileAccept() {
        return Facets.fileAccept(getMetaModel()).orElse(null);
    }

    @Override
    default boolean isRequired() {
        return !getMetaModel().isOptional();
    }

    @Override
    default ObjectSpecification getElementType() {
        return getMetaModel().getElementType();
    }

    @Override
    default boolean hasObjectAutoComplete() {
        return Facets.autoCompleteIsPresent(getElementType());
    }

    @Override
    default int getParameterIndex() {
        return getMetaModel().getParameterIndex();
    }

    @Override
    default String getCssClass() {
        return getUiParameter().getCssClass();
    }

    @Override
    default String getIdentifier() {
        return getUiParameter().getIdentifier();
    }

    @Override
    default boolean whetherHidden() {
        return getUiParameter().whetherHidden();
    }

    @Override
    default Optional<InteractionVeto> disabledReason() {
        return getUiParameter().disabledReason();
    }

    @Override
    default ActionInteractionHead getPendingParamHead() {
        return getMetaModel().getAction().actionInteractionHead(getUiParameter().getOwner());
    }

}
