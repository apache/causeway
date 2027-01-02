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

import org.apache.causeway.applib.annotation.Where;
import org.apache.causeway.core.metamodel.consent.InteractionInitiatedBy;
import org.apache.causeway.core.metamodel.interactions.managed.MemberInteraction.AccessIntent;

/**
 * The (initiatedBy, where, accessIntent) triple describing an access: who is
 * initiating it, from where, and with what intent.
 *
 * <h2>Why</h2>
 *
 * Clients should not hardcode {@code InteractionInitiatedBy} and {@code Where}
 * literals at each consent callsite (CWE-863; CAUSEWAY-4086).  Instead a single
 * context value is constructed once - eg. via {@link #forUser()} - and threaded
 * through hull access methods, so that the authorization semantics of a request
 * are stated in one place and can be changed in one place.
 *
 * <h2>InteractionInitiatedBy semantics</h2>
 * Only {@link InteractionInitiatedBy#USER} enforces visibility/consent;
 * {@link InteractionInitiatedBy#FRAMEWORK} and {@link InteractionInitiatedBy#PASS_THROUGH}
 * are always authorized by contract, so any visibility query made with those is
 * a no-op.
 *
 * @see MemberAccess
 */
public record MemberAccessContext(
        InteractionInitiatedBy initiatedBy,
        Where where,
        AccessIntent accessIntent) {

    /**
     * An access initiated by the end-user: must be authorized, with
     * transactions, with publishing, with domain events; the only context that
     * actually enforces visibility/consent.
     */
    public static MemberAccessContext forUser() {
        return new MemberAccessContext(InteractionInitiatedBy.USER, Where.ANYWHERE, AccessIntent.ACCESS);
    }

    /**
     * An access initiated by the framework: always authorized by contract, with
     * transactions, with publishing, with domain events.
     */
    public static MemberAccessContext forFramework() {
        return new MemberAccessContext(InteractionInitiatedBy.FRAMEWORK, Where.ANYWHERE, AccessIntent.ACCESS);
    }

    /**
     * An access initiated in pass-through mode: always authorized, no
     * transactions, no publishing, no domain events; eg. used for
     * serialization and de-serialization.
     */
    public static MemberAccessContext forPassThrough() {
        return new MemberAccessContext(InteractionInitiatedBy.PASS_THROUGH, Where.ANYWHERE, AccessIntent.ACCESS);
    }

}
