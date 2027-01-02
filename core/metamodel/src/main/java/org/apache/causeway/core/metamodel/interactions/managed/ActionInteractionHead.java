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
package org.apache.causeway.core.metamodel.interactions.managed;

import org.jspecify.annotations.NonNull;

import org.apache.causeway.commons.collections.Can;
import org.apache.causeway.core.metamodel.consent.InteractionInitiatedBy;
import org.apache.causeway.core.metamodel.interactions.InteractionHead;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.feature.MemberHandle;
import org.apache.causeway.core.metamodel.spec.feature.ObjectAction;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public record ActionInteractionHead(
    @NonNull InteractionHead interactionHead,
    @NonNull ObjectAction objectAction)
implements HasMetaModel<ObjectAction> {

    @Override public ObjectAction getMetaModel() { return objectAction(); }
    public ManagedObject owner() { return interactionHead.owner(); }
    public ManagedObject target() { return interactionHead.target(); }

    /**
     * See step 1 'Fill in defaults' in
     * <a href="https://cwiki.apache.org/confluence/display/CAUSEWAY/ActionParameterNegotiation">
     * ActionParameterNegotiation (wiki)
     * </a>
     */
    public ParameterNegotiationModel defaults(final ManagedAction managedAction) {

        // init with empty values
        var pendingParamModel = ParameterNegotiationModel.of(managedAction, emptyParameterValues());

        // fill in the parameter defaults with a single sweep through all default providing methods in order,
        // updating the pendingParamModel at each iteration
        //
        // SECURITY (CAUSEWAY-4086, C5): the default is deliberately not gated on the
        // parameter visibility.  The default is value plumbing that keeps the action
        // invocable - in particular it keeps a mandatory parameter valid (gating it would
        // leave a hidden mandatory parameter empty and fire the mandatory veto; see the
        // phase-1 revert 15d6a143670).  It is not a disclosure: a hidden parameter is not
        // rendered, so its pending value never reaches the user.  Choices and autocomplete
        // (the disclosures) are gated on visibility; the default (the value) is not.
        for(var param : getMetaModel().getParameters()) {
            pendingParamModel = pendingParamModel
                .withParamValue(param.getParameterIndex(),
                        MemberHandle.Unsafe.getDefault(pendingParamModel, param, InteractionInitiatedBy.USER));
        }

        return pendingParamModel;
    }

    // -- HELPER

    /**
     * Immutable tuple of ManagedObjects, each representing {@code null} and each holding
     * the corresponding parameter's {@code ObjectSpecification}.
     * <p>
     * The size of the tuple corresponds to the number of parameters.
     */
    private Can<ManagedObject> emptyParameterValues() {
        return getMetaModel().getParameters().stream()
            .map(objectActionParameter->
                ManagedObject.empty(objectActionParameter.getElementType()))
            .collect(Can.toCan());
    }

}
