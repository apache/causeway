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
package org.apache.causeway.core.hull;

import org.apache.causeway.commons.collections.Can;
import org.apache.causeway.core.metamodel.consent.Consent;
import org.apache.causeway.core.metamodel.interactions.InteractionHead;
import org.apache.causeway.core.metamodel.interactions.managed.InteractionVeto;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.feature.ObjectAction;

import lombok.experimental.UtilityClass;

/**
 * Hull pipeline for invoking a domain action: {@link #negotiate negotiate}, then
 * {@link #execute execute}, returning a non-generic {@link ActionInvocationOutcome}.
 * Shared by all Causeway clients (the GraphQL, RestfulObjects and Wicket viewers,
 * and the WrapperFactory).
 *
 * <h2>Why</h2>
 *
 * The check-and-execute sequence for an action invocation was re-implemented - and
 * had to be patched separately - at every client callsite (eg. the GraphQL
 * {@code SimpleMutationForAction} and {@code RichMutationForAction} resolvers),
 * each with its own slightly different ordering and error vocabulary (CWE-863;
 * CAUSEWAY-4086).  This pipeline states the sequence once:
 * <ol>
 * <li><i>Negotiate</i> - bundle the action, its owner, the {@link MemberAccessContext}
 * and the arguments into an {@link ActionInvocationNegotiation}.</li>
 * <li><i>Validate</i> - the action's own visibility, usability and argument-set
 * validity consents, evaluated in order.</li>
 * <li><i>Execute</i> - invoke the action, or deny with the governing veto.</li>
 * </ol>
 *
 * <h2>Order of checks</h2>
 *
 * The checks mirror the metamodel's own invocation pipeline ({@code ManagedAction}),
 * in order: {@code isVisible} (a veto becomes {@link InteractionVeto#hidden}), then
 * {@code isUsable} (a veto becomes {@link InteractionVeto#readonly}), then the
 * interaction head and argument-set validity (a veto becomes
 * {@link InteractionVeto#invalid}); only then is the action executed.  A denied
 * invocation never executes the action, and the first veto encountered governs.
 *
 * <h2>Object-level visibility</h2>
 *
 * Object-level visibility (CAUSEWAY-4050) is <i>not</i> part of this pipeline: it
 * concerns the target object rather than the action, and not every client enforces
 * it identically.  Callers that must enforce it do so before negotiating (see
 * {@link ObjectResolution#isObjectVisible}).
 *
 * @see ActionInvocationOutcome
 * @see ActionInvocationNegotiation
 * @see MemberAccessContext
 */
@UtilityClass
public final class ActionInvocationPipeline {

    /**
     * Negotiates an invocation of {@code action} on {@code target}, to be executed
     * by {@link #execute} under {@code context}, passing {@code arguments} (already
     * extracted by the caller - see {@link ActionInvocationNegotiation}).
     */
    public static ActionInvocationNegotiation negotiate(
            final ManagedObject target,
            final ObjectAction action,
            final MemberAccessContext context,
            final Can<ManagedObject> arguments) {
        return new ActionInvocationNegotiation(action, target, context, arguments);
    }

    /**
     * Executes a negotiated invocation: validates the action's visibility, usability
     * and argument-set validity (in that order), and executes it only if all pass.
     *
     * @return a {@link ActionInvocationOutcome.Granted} carrying the action's
     *         result, or an {@link ActionInvocationOutcome.Denied} carrying the
     *         governing {@link InteractionVeto}.
     */
    public static ActionInvocationOutcome execute(final ActionInvocationNegotiation negotiation) {
        final var action = negotiation.action();
        final var actionOwner = negotiation.actionOwner();
        final var context = negotiation.context();
        final var arguments = negotiation.arguments();

        final var initiatedBy = context.initiatedBy();
        final var where = context.where();

        final Consent visible = action.isVisible(actionOwner, initiatedBy, where);
        if (visible.isVetoed()) {
            return new ActionInvocationOutcome.Denied(InteractionVeto.hidden(visible));
        }

        final Consent usable = action.isUsable(actionOwner, initiatedBy, where);
        if (usable.isVetoed()) {
            return new ActionInvocationOutcome.Denied(InteractionVeto.readonly(usable));
        }

        final InteractionHead head = action.interactionHead(actionOwner);

        final Consent valid = action.isArgumentSetValid(head, arguments, initiatedBy);
        if (valid.isVetoed()) {
            return new ActionInvocationOutcome.Denied(InteractionVeto.invalid(valid));
        }

        final ManagedObject result = action.execute(head, arguments, initiatedBy);
        return result == null
                ? new ActionInvocationOutcome.Granted(ManagedObject.empty(action.getReturnType()))
                : new ActionInvocationOutcome.Granted(result);
    }

}