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
import java.util.function.UnaryOperator;

import org.apache.causeway.commons.binding.Bindable;
import org.apache.causeway.commons.binding.Observable;
import org.apache.causeway.commons.collections.Can;

import org.apache.causeway.core.hull.InteractionOutcome;
import org.apache.causeway.core.metamodel.interactions.managed.InteractionVeto;
import org.apache.causeway.core.metamodel.interactions.managed.PropertyNegotiationModel;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.ObjectSpecification;

/**
 * A {@link ValueNegotiation} that delegates to the legacy {@link PropertyNegotiationModel}.  (CAUSEWAY-4086)
 * <p>
 *     This is a temporary migration bridge: it lets viewer code depend on {@link ValueNegotiation}
 *     while the underlying editing state is still the legacy metamodel-internal model.  Once the
 *     viewers have been repointed, this is replaced by a hull-{@code MemberAccess}-backed
 *     implementation and the legacy model is deleted.
 * </p>
 * <p>
 *     Every operation delegates verbatim, so behaviour is identical to the legacy model.
 * </p>
 */
final class ValueNegotiationLegacyAdapter implements ValueNegotiation {

    private final PropertyNegotiationModel delegate;

    ValueNegotiationLegacyAdapter(final PropertyNegotiationModel delegate) {
        this.delegate = delegate;
    }

    @Override
    public ObjectSpecification getElementType() {
        return delegate.getElementType();
    }

    @Override
    public Bindable<ManagedObject> getValue() {
        return delegate.getValue();
    }

    @Override
    public Observable<String> getValueAsTitle() {
        return delegate.getValueAsTitle();
    }

    @Override
    public Observable<String> getValueAsHtml() {
        return delegate.getValueAsHtml();
    }

    @Override
    public boolean isValueAsParsableTextSupported() {
        return delegate.isValueAsParsableTextSupported();
    }

    @Override
    public Bindable<String> getValueAsParsableText() {
        return delegate.getValueAsParsableText();
    }

    @Override
    public Observable<String> getValidationMessage() {
        return delegate.getValidationMessage();
    }

    @Override
    public Bindable<String> getSearchArgument() {
        return delegate.getSearchArgument();
    }

    @Override
    public Observable<Can<ManagedObject>> getChoices() {
        return delegate.getChoices();
    }

    @Override
    public void update(final UnaryOperator<ManagedObject> updater) {
        delegate.update(updater);
    }

    @Override
    public void clear() {
        delegate.clear();
    }

    @Override
    public boolean isPresent() {
        return delegate.isPresent();
    }

    @Override
    public boolean whetherHidden() {
        return delegate.whetherHidden();
    }

    @Override
    public Optional<InteractionVeto> disabledReason() {
        return delegate.disabledReason();
    }

    @Override
    public void activateValidationFeedback() {
        delegate.activateValidationFeedback();
    }

    @Override
    public void invalidateChoicesAndValidation() {
        delegate.invalidateChoicesAndValidation();
    }

    @Override
    public InteractionOutcome submit() {
        // outcome-aware commit: modifyProperty checks visibility then validity and commits only
        // if allowed; the legacy submit() discarded that veto, here it is surfaced as the outcome.
        var managedProperty = delegate.getManagedProperty();
        var veto = managedProperty.modifyProperty(getValue().getValue());
        delegate.isCurrentValueAbsent().invalidate();
        return veto.isPresent()
            ? new InteractionOutcome.Denied(veto.get())
            : new InteractionOutcome.Single(managedProperty.getOwner());
    }

}