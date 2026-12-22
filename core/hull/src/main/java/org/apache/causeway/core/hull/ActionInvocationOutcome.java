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

import org.apache.causeway.core.metamodel.interactions.managed.InteractionVeto;
import org.apache.causeway.core.metamodel.object.ManagedObject;

/**
 * The outcome of a negotiated action invocation: either the action was
 * {@link Granted} - and its result is the enclosed {@link ManagedObject} - or it was
 * {@link Denied} - and the enclosing {@link InteractionVeto} is the pre-categorised
 * denial reason.
 *
 * <h2>Why</h2>
 *
 * Viewers used to interleave the metamodel's consent checks with their own error
 * handling at each action-invocation callsite (eg. the GraphQL mutation resolvers),
 * re-deriving the denial vocabulary per client (CWE-863; CAUSEWAY-4086).  A single
 * outcome type lets the hull decide <i>whether</i> an action may execute and why not,
 * while each viewer maps the outcome onto its own error vocabulary at the edge,
 * instead of restating the authorization logic per callsite.
 *
 * <h2>Non-generic by design</h2>
 *
 * The payload is always a {@link ManagedObject}, so this type is not generic:
 * {@code ObjectAction.execute(...)} already returns a {@code ManagedObject}, and the
 * pipeline normalizes a {@code null} result (void action) to
 * {@code ManagedObject.empty(action.getReturnType())} - so a void action is a
 * {@code Granted} whose payload is an empty {@code ManagedObject} rather than
 * {@code null}.  If the hull ever needs raw pojo results that resist adaptation, a
 * generic can be reintroduced then.
 *
 * <h2>Security caveat</h2>
 *
 * {@code NOT_FOUND} vs {@code HIDDEN} can disclose that an object exists; viewers
 * that must not disclose (GraphQL, RestfulObjects) collapse both to one opaque error
 * at the edge.
 *
 * @see ActionInvocationPipeline
 * @see ActionInvocationNegotiation
 * @see InteractionVeto.VetoType
 */
public sealed interface ActionInvocationOutcome {

    /**
     * The action executed; {@code payload} is the resulting {@link ManagedObject}.
     * For a void action the pipeline normalizes the {@code null} result to
     * {@code ManagedObject.empty(returnType)}, so the payload is never {@code null}.
     */
    record Granted(ManagedObject payload) implements ActionInvocationOutcome {
    }

    /**
     * The action was denied; {@code veto} is the pre-categorised denial reason
     * ({@link InteractionVeto#vetoType()}), which viewers map onto their own error
     * vocabulary instead of re-deriving it.
     */
    record Denied(InteractionVeto veto) implements ActionInvocationOutcome {
    }

}