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
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.ObjectSpecification;

/**
 * The editing state of a single value - eg the pending value of a property in a form.
 * <p>
 *     This is the viewer-owned counterpart of the metamodel-internal editing-state contract
 *     (historically {@code ManagedValue} / {@code PropertyNegotiationModel} in
 *     {@code interactions.managed}).  It exists so that viewers depend on a viewer-commons
 *     abstraction rather than on metamodel internals (CAUSEWAY-4086).
 * </p>
 * <p>
 *     The semantic operations (validation, choices, autocomplete, consent, submission) are
 *     ultimately backed by the hull's {@code MemberAccess}; the pending-value holder and the
 *     reactive/validation-feedback layer live here, in the viewer layer that owns forms.
 * </p>
 *
 * @see UiProperty#getPendingPropertyModel()
 */
public interface ValueNegotiation {

    /**
     * @return the specification of the value's type.
     */
    ObjectSpecification getElementType();

    /**
     * @return the pending value, as a {@link Bindable} so a form can read and update it.
     */
    Bindable<ManagedObject> getValue();

    /**
     * @return the pending value rendered as a title (eg via the value type's renderer).
     */
    Observable<String> getValueAsTitle();

    /**
     * @return the pending value rendered as HTML (eg via the value type's renderer).
     */
    Observable<String> getValueAsHtml();

    /**
     * @return whether the value type supports parsing from parsable text (eg via a parser).
     */
    boolean isValueAsParsableTextSupported();

    /**
     * @return the pending value as parsable text, for text-based editing.
     */
    Bindable<String> getValueAsParsableText();

    /**
     * @return the validation message for the pending value, reactive.
     */
    Observable<String> getValidationMessage();

    /**
     * @return the search argument used for autocomplete, as a {@link Bindable}.
     */
    Bindable<String> getSearchArgument();

    /**
     * @return the choices for the value, reactive.
     */
    Observable<Can<ManagedObject>> getChoices();

    /**
     * Updates the pending value.
     */
    void update(UnaryOperator<ManagedObject> updater);

    /**
     * Clears the pending value to an empty value.
     */
    void clear();

    /**
     * @return whether the pending value is present (not absent, null or empty).
     */
    boolean isPresent();

    /**
     * @return whether this value is hidden in the current context.
     */
    boolean whetherHidden();

    /**
     * @return the reason this value is disabled (read-only), if any.
     */
    Optional<InteractionVeto> disabledReason();

    /**
     * Activates validation feedback, eg so the validation message is surfaced as the user edits.
     */
    void activateValidationFeedback();

    /**
     * Invalidates any cached choices and validation, so that they are reassessed.
     */
    void invalidateChoicesAndValidation();

    /**
     * Submits (commits) the pending value into the owning object.
     *
     * @return the outcome: {@link InteractionOutcome.Single} if committed, or
     *         {@link InteractionOutcome.Denied} if vetoed (eg hidden or invalid).
     */
    InteractionOutcome submit();

}