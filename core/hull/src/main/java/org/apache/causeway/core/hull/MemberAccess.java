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

import java.util.Optional;

import org.apache.causeway.commons.collections.Can;
import org.apache.causeway.core.metamodel.consent.Consent;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.feature.MemberHandle.CollectionHandle;
import org.apache.causeway.core.metamodel.spec.feature.MemberHandle.PropertyHandle;
import org.apache.causeway.core.metamodel.spec.feature.ObjectMember;
import org.apache.causeway.core.metamodel.spec.feature.OneToManyAssociation;
import org.apache.causeway.core.metamodel.spec.feature.OneToOneAssociation;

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
 * Phase 1 (CAUSEWAY-4086) provided the consent checks ({@link #visibility()},
 * {@link #usability()}); phase 6 adds the checked {@link #read()}, {@link #write()}
 * and {@link #choices()} operations, which delegate to the metamodel's checked
 * handles and fuse the consent check with the access (analysis finding S4).
 * A consent veto maps to an empty result - these operations do not throw.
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

    // -- CHECKED ACCESS (phase 6)

    /**
     * Checked read: the member's current value (for a property) or contents
     * (for a collection).
     *
     * <p>
     *     Delegates to the metamodel's checked handle, which evaluates the
     *     member's visibility in this context before accessing it.  A consent
     *     veto maps to {@link Optional#empty()} - this does not throw, so a
     *     hidden member is indistinguishable from one without a value (the
     *     same "existence not disclosed" stance as {@link ObjectResolution}).
     *     A client that must distinguish, or report, the denial can check
     *     {@link #visibility()} first.
     * </p>
     *
     * @return the value/contents, or empty if the member is hidden
     * @throws IllegalArgumentException if the member is neither a property nor a collection (an API misuse, distinct from a consent veto)
     */
    public Optional<ManagedObject> read() {
        if(member instanceof OneToOneAssociation prop) {
            return propertyHandle(prop).get(onVeto -> {});
        }
        if(member instanceof OneToManyAssociation coll) {
            return collectionHandle(coll).get(onVeto -> {});
        }
        throw new IllegalArgumentException("read() is supported for property and collection members only, but the member is: " + member);
    }

    /**
     * Checked write: sets a property's value, provided the member is visible,
     * usable and the proposed value is valid.
     *
     * <p>
     *     Delegates to the metamodel handle's {@code validateAndSet}, which
     *     checks visibility, usability and validity (in that order) before
     *     setting.  A consent veto maps to {@link Optional#empty()} - this does
     *     not throw.  A client that must report the denial can check
     *     {@link #visibility()} / {@link #usability()} first.
     * </p>
     *
     * @param proposedValue the new value, as a {@link ManagedObject}
     * @return the updated target on success, or empty if the write was vetoed
     * @throws IllegalArgumentException if the member is not a property (an API misuse, distinct from a consent veto)
     */
    public Optional<ManagedObject> write(final ManagedObject proposedValue) {
        if(member instanceof OneToOneAssociation prop) {
            final boolean set = propertyHandle(prop).validateAndSet(proposedValue, onVeto -> {});
            return set
                    ? Optional.of(target)
                    : Optional.empty();
        }
        throw new IllegalArgumentException("write() is supported for property members only, but the member is: " + member);
    }

    /**
     * Checked choices: a property's choice options.
     *
     * <p>
     *     Delegates to the metamodel handle, which evaluates the member's
     *     visibility in this context.  A consent veto maps to an empty
     *     {@link Can} - this does not throw.
     * </p>
     *
     * @return the choices, or empty if the member is hidden or has none
     * @throws IllegalArgumentException if the member is not a property (an API misuse, distinct from a consent veto)
     */
    public Can<ManagedObject> choices() {
        if(member instanceof OneToOneAssociation prop) {
            return propertyHandle(prop).getChoices(onVeto -> {});
        }
        throw new IllegalArgumentException("choices() is supported for property members only, but the member is: " + member);
    }

    // -- HANDLE CONSTRUCTION

    private PropertyHandle propertyHandle(final OneToOneAssociation prop) {
        return new PropertyHandle(target, prop, context.initiatedBy(), context.where());
    }

    private CollectionHandle collectionHandle(final OneToManyAssociation coll) {
        return new CollectionHandle(target, coll, context.initiatedBy(), context.where());
    }

}
