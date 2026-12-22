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
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.feature.ObjectAction;

/**
 * A negotiated action invocation: the {@link ObjectAction} to execute, the
 * {@link ManagedObject} it is executed on, the {@link MemberAccessContext} the
 * invocation is authorised under, and the arguments to pass to it.
 *
 * <h2>Why</h2>
 *
 * Bundling the action, its owner, the access context and the arguments into one
 * value lets the {@link ActionInvocationPipeline} execute an invocation without
 * callers restating the negotiation at each callsite (CAUSEWAY-4086), and lets the
 * pipeline evolve (eg. adding per-param veto collection) without touching every
 * client.
 *
 * <h2>Why arguments are supplied, not extracted</h2>
 *
 * Extracting arguments from a request is client-specific: the GraphQL viewer
 * marshals them from the {@code DataFetchingEnvironment} (simple vs rich actions
 * differ), and other viewers will do the same from their own request models.  The
 * hull therefore receives the arguments ready-made, and remains client-agnostic.
 *
 * @see ActionInvocationPipeline
 * @see ActionInvocationOutcome
 */
public record ActionInvocationNegotiation(
        ObjectAction action,
        ManagedObject actionOwner,
        MemberAccessContext context,
        Can<ManagedObject> arguments) {

}