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

import org.apache.causeway.core.metamodel.consent.Consent;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.feature.ObjectMember;

/**
 * Checked, context-bound access to a single member (property, collection or
 * action) of a managed object: the member's consent is evaluated in the
 * context of who is asking, rather than with per-callsite hardcoded
 * authorization literals.
 *
 * <h2>Why</h2>
 *
 * Viewers used to scatter {@code new XxxHandle(mo, member, USER, ANYWHERE)} +
 * {@code visibility().isVetoed()} patterns across their resolvers, so that a
 * member the {@code Authorizor} would hide could still be read (CWE-863;
 * CAUSEWAY-4050, CAUSEWAY-4086).  A hull record binds the member to its target
 * and to a {@link MemberAccessContext}, so that clients delegate the consent
 * decision here instead of restating it per callsite.
 *
 * <h2>Semantics</h2>
 * Mirrors the metamodel handles ({@code PropertyHandle}, {@code CollectionHandle},
 * {@code ActionHandle}) exactly: a {@code PASS_THROUGH} initiator short-circuits
 * to {@link Consent.Allow#DEFAULT}; otherwise the member's own
 * {@code isVisible()}/{@code isUsable()} consent is evaluated, and only a
 * {@code USER}-initiated context can actually veto.
 *
 * <p>
 * Phase 1 (CAUSEWAY-4086) provides the consent checks only; the checked
 * read/write/choices operations of the {@code BoundMember} sketch follow in
 * later phases.
 * </p>
 *
 * @see MemberAccessContext
 */
public record MemberAccess(
        ManagedObject target,
        ObjectMember member,
        MemberAccessContext context) {

    /**
     * The visibility consent for this member, evaluated in this context.
     */
    public Consent visibility() {
        return context.initiatedBy().isPassThrough()
                ? Consent.Allow.DEFAULT
                : member.isVisible(target, context.initiatedBy(), context.where());
    }

    /**
     * The usability consent for this member, evaluated in this context.
     */
    public Consent usability() {
        return context.initiatedBy().isPassThrough()
                ? Consent.Allow.DEFAULT
                : member.isUsable(target, context.initiatedBy(), context.where());
    }

}
