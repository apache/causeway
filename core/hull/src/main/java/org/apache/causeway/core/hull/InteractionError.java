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

import org.apache.causeway.applib.Identifier;
import org.apache.causeway.core.metamodel.interactions.managed.InteractionVeto;
import org.apache.causeway.core.metamodel.spec.feature.ObjectMember;

/**
 * The client-agnostic representation of a failed interaction with a member:
 * why the client could not see, use, or invoke the member.
 *
 * <h2>Why</h2>
 *
 * Clients need to react to failed interactions (eg. render a 404, suppress a
 * field, raise a domain-specific error), but should not be forced to depend on
 * applib's exception hierarchy ({@code HiddenException}, {@code DisabledException},
 * {@code InvalidException}) or on the interaction event model.
 * {@code InteractionError} states the outcome as data: a sealed hierarchy of
 * what went wrong, together with the {@link InteractionVeto} that explains it.
 *
 * <h2>Mapping to client exceptions</h2>
 *
 * Applib exceptions derive their message, identifier and advisor class from an
 * {@code InteractionEvent}, which hull does not construct; so mapping an
 * {@code InteractionError} back to an applib exception requires the client to
 * supply (or reconstruct) the corresponding event.  Hull therefore keeps
 * {@code InteractionError} as a pure value: the veto carries the reason
 * ({@link InteractionVeto#getReason()}), while event-based clients keep using
 * the consent's own {@code interactionResult()}.
 *
 * @see MemberAccess
 * @see InteractionVeto
 */
public sealed interface InteractionError
        permits InteractionError.Hidden, InteractionError.Disabled, InteractionError.Invalid, InteractionError.NotFound {

    /**
     * The veto explaining this error.
     */
    InteractionVeto veto();

    /**
     * Maps a denied interaction outcome to a client-agnostic error for the given
     * member.
     *
     * <p>
     *     The hull checked operations ({@link MemberAccess} read/write, and
     *     {@link ActionInvocationPipeline} execute) veto with {@code HIDDEN},
     *     {@code READONLY} or {@code INVALID}, which map to {@link Hidden},
     *     {@link Disabled} and {@link Invalid} respectively.
     * </p>
     *
     * @throws IllegalArgumentException if the veto type is not one the checked
     *                                  operations produce (an API misuse)
     */
    static InteractionError from(final ObjectMember member, final InteractionOutcome.Denied denied) {
        final var veto = denied.veto();
        return switch(veto.vetoType()) {
            case HIDDEN   -> new Hidden(member, veto);
            case READONLY -> new Disabled(member, veto);
            case INVALID  -> new Invalid(member, veto);
            default -> throw new IllegalArgumentException(
                    "veto type not mappable to an InteractionError: " + veto.vetoType());
        };
    }

    /**
     * The member is hidden (not visible) in the given context.
     */
    record Hidden(ObjectMember member, InteractionVeto veto) implements InteractionError {
    }

    /**
     * The member is visible but disabled (not usable) in the given context.
     */
    record Disabled(ObjectMember member, InteractionVeto veto) implements InteractionError {
    }

    /**
     * The member is visible and usable, but the interaction with it is invalid
     * (eg. arguments are invalid).
     */
    record Invalid(ObjectMember member, InteractionVeto veto) implements InteractionError {
    }

    /**
     * The member does not exist (or cannot be located) in the target's spec;
     * eg. the result of a member lookup miss.
     */
    record NotFound(Identifier.Type type, String memberId) implements InteractionError {

        @Override
        public InteractionVeto veto() {
            return InteractionVeto.notFound(type, memberId);
        }
    }

}
