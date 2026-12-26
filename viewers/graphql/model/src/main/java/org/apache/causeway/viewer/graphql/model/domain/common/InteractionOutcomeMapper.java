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
package org.apache.causeway.viewer.graphql.model.domain.common;

import org.apache.causeway.core.hull.InteractionOutcome;
import org.apache.causeway.core.metamodel.spec.feature.ObjectAction;
import org.apache.causeway.viewer.graphql.model.exceptions.DisabledException;
import org.apache.causeway.viewer.graphql.model.exceptions.HiddenException;

import lombok.experimental.UtilityClass;

/**
 * Maps a hull {@link InteractionOutcome} onto the GraphQL viewer's error
 * vocabulary, at the edge, instead of each action-invocation callsite
 * re-deriving the consent checks and their denial reasons
 * (CWE-863; CAUSEWAY-4086).
 * <p>
 * Parity with the pre-pipeline resolvers is intentional:
 * <ul>
 * <li>{@code Single} - the resulting pojo.</li>
 * <li>{@code Empty} - a void action, whose pojo is {@code null}.</li>
 * <li>{@code Denied}(HIDDEN) - {@link HiddenException}.</li>
 * <li>{@code Denied}(READONLY) - {@link DisabledException}.</li>
 * <li>any other denial - {@link IllegalArgumentException} carrying the veto's
 *     reason (eg. an invalid argument set), defaulting to {@code "Invalid"}.</li>
 * </ul>
 *
 * @see InteractionOutcome
 */
@UtilityClass
public final class InteractionOutcomeMapper {

    /**
     * Maps the given {@code outcome} onto the GraphQL viewer's vocabulary;
     * throws for any denial.
     */
    public Object map(final InteractionOutcome outcome, final ObjectAction objectAction) {
        return switch (outcome) {
            case InteractionOutcome.Single single -> single.element().getPojo();
            case InteractionOutcome.Empty ignored -> null;
            case InteractionOutcome.Multiple ignored -> throw new IllegalStateException("Unexpected multiple-value outcome for action invocation of: " + objectAction);
            case InteractionOutcome.Denied denied -> throw denialAsException(denied, objectAction);
        };
    }

    /**
     * Builds the exception corresponding to a denial: HIDDEN maps to
     * {@link HiddenException}, READONLY to {@link DisabledException}, and anything
     * else to an {@link IllegalArgumentException} carrying the veto's reason (eg. an
     * invalid argument set).
     */
    private static RuntimeException denialAsException(
            final InteractionOutcome.Denied denied,
            final ObjectAction objectAction) {
        return switch (denied.veto().vetoType()) {
            case HIDDEN -> new HiddenException(objectAction.getFeatureIdentifier());
            case READONLY -> new DisabledException(objectAction.getFeatureIdentifier());
            case null, default -> new IllegalArgumentException(denied.veto().getReasonAsString().orElse("Invalid"));
        };
    }
}
