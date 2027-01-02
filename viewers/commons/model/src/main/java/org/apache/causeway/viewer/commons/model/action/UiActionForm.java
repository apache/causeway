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
package org.apache.causeway.viewer.commons.model.action;

import java.util.stream.Stream;

import org.apache.causeway.applib.annotation.Where;
import org.apache.causeway.commons.collections.Can;
import org.apache.causeway.commons.internal.assertions._Assert;
import org.apache.causeway.core.hull.MemberAccess;
import org.apache.causeway.core.hull.MemberAccessContext;
import org.apache.causeway.core.metamodel.consent.Consent;
import org.apache.causeway.core.metamodel.consent.Consent.Veto;
import org.apache.causeway.core.metamodel.consent.InteractionInitiatedBy;
import org.apache.causeway.core.metamodel.interactions.managed.MemberInteraction;
import org.apache.causeway.core.metamodel.object.ManagedObjects;
import org.apache.causeway.core.metamodel.object.MmTitleUtils;
import org.apache.causeway.viewer.commons.model.UiModel;
import org.apache.causeway.viewer.commons.model.attrib.UiParameter;
import org.apache.causeway.viewer.commons.model.mixin.HasTitle;

public interface UiActionForm
extends
    UiModel,
    HasTitle,
    HasActionInteraction {

    Stream<? extends UiParameter> streamPendingParamUiModels();

    // -- USABILITY

    default Consent getUsabilityConsent(final Where where) {
        return new MemberAccess(
                getActionOwner(),
                getAction(),
                new MemberAccessContext(InteractionInitiatedBy.USER, where, MemberInteraction.AccessIntent.ACCESS))
                .usability();
    }

    // -- VISABILITY

    default Consent getVisibilityConsent(final Where where) {

        // guard against missing action owner
        var actionOwner = getActionOwner();
        if(ManagedObjects.isNullOrUnspecifiedOrEmpty(actionOwner))
            return Veto.DEFAULT; // veto, so we don't render the action

        // check whether action owner type is hidden
        if (getActionOwner().objSpec().isHidden())
            return Veto.DEFAULT;

        return new MemberAccess(
                actionOwner,
                getAction(),
                new MemberAccessContext(InteractionInitiatedBy.USER, where, MemberInteraction.AccessIntent.ACCESS))
                .visibility();
    }

    // -- VALIDITY

    default Consent getValidityConsent() {

        var proposedArguments = streamPendingParamUiModels()
                .map(UiParameter::getValue)
                .collect(Can.toCan());

        _Assert.assertEquals(getAction().getParameterCount(), proposedArguments.size());

        var head = getAction().interactionHead(getActionOwner());

        return getAction().isArgumentSetValid(
                head,
                proposedArguments,
                InteractionInitiatedBy.USER);

    }

    // -- HAS TITLE

    @Override
    default String getTitle() {
        var owner = getActionOwner();

        var buf = new StringBuilder();

        streamPendingParamUiModels()
        .filter(paramModel->paramModel.getParameterNegotiationModel()
                .getVisibilityConsent(paramModel.getParameterIndex()).isAllowed())
        .map(UiParameter::getValue)
        .forEach(paramValue->{
            if(buf.length() > 0) {
                buf.append(",");
            }
            buf.append(MmTitleUtils.abbreviatedTitleOf(paramValue, 8, "..."));
        });
        return owner.getTitle() + "." + getFriendlyName()
            + (buf.length()>0
                    ?"(" + buf.toString() + ")"
                    :"");
    }

}
