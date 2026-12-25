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
import org.apache.causeway.core.metamodel.interactions.managed.InteractionVeto;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.object.ManagedObjects;
import org.apache.causeway.core.metamodel.object.MmVisibilityUtils;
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
 * {@link #read()} and {@link #write()} return an {@link InteractionOutcome}: a
 * consent veto is an {@link InteractionOutcome.Denied}, never a throw;
 * {@link #choices()} maps a veto to an empty {@link Can}.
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
     *     Checks the member's visibility in this context, then delegates to the
     *     metamodel's checked handle.  A hidden member yields an
     *     {@link InteractionOutcome.Denied}; a visible property yields an
     *     {@link InteractionOutcome.Single}, or an {@link InteractionOutcome.Empty}
     *     if it holds no value; a visible collection yields an
     *     {@link InteractionOutcome.Multiple}, possibly empty - and, for a
     *     USER-initiated context, excluding elements the user may not see
     *     (hidden, removed or transient objects), mirroring the data-table row
     *     filter; a framework/pass-through read is unaffected.  Never throws on
     *     a veto.
     * </p>
     *
     * @return the outcome of the read
     * @throws IllegalArgumentException if the member is neither a property nor a collection (an API misuse, distinct from a consent veto)
     */
    public InteractionOutcome read() {
        if(member instanceof OneToOneAssociation prop) {
            final Consent visibility = visibility();
            if(visibility.isVetoed()) {
                return new InteractionOutcome.Denied(InteractionVeto.hidden(visibility));
            }
            final var value = propertyHandle(prop).get(onVeto -> {});
            if(value.isPresent()) {
                return new InteractionOutcome.Single(value.get());
            }
            return new InteractionOutcome.Empty(prop.getElementType());
        }
        if(member instanceof OneToManyAssociation coll) {
            final Consent visibility = visibility();
            if(visibility.isVetoed()) {
                return new InteractionOutcome.Denied(InteractionVeto.hidden(visibility));
            }
            final Can<ManagedObject> elements = collectionHandle(coll).get(onVeto -> {})
                    .map(ManagedObjects::unpack)
                    .orElseGet(Can::empty)
                    // SECURITY (CAUSEWAY-4086): exclude elements this initiator may not
                    // see (hidden, removed or transient objects), mirroring the data-table
                    // row filter; only USER-initiated contexts enforce element visibility,
                    // so framework/pass-through reads are unaffected.
                    .filter(MmVisibilityUtils.filterOn(context.initiatedBy()));
            return new InteractionOutcome.Multiple(elements);
        }
        throw new IllegalArgumentException("read() is supported for property and collection members only, but the member is: " + member);
    }

    /**
     * Checked write: sets a property's value, provided the member is visible,
     * usable and the proposed value is valid.
     *
     * <p>
     *     Checks visibility, usability and validity (in that order), then
     *     delegates the actual set to the metamodel handle's
     *     {@code validateAndSet}.  A veto at any check yields an
     *     {@link InteractionOutcome.Denied} carrying the governing
     *     {@link InteractionVeto}; success yields an {@link InteractionOutcome.Single}
     *     carrying the updated target.  Never throws on a veto.
     * </p>
     *
     * @param proposedValue the new value, as a {@link ManagedObject}
     * @return the outcome of the write
     * @throws IllegalArgumentException if the member is not a property (an API misuse, distinct from a consent veto)
     */
    public InteractionOutcome write(final ManagedObject proposedValue) {
        if(member instanceof OneToOneAssociation prop) {
            final var handle = propertyHandle(prop);
            final Consent visibility = visibility();
            if(visibility.isVetoed()) {
                return new InteractionOutcome.Denied(InteractionVeto.hidden(visibility));
            }
            final Consent usability = usability();
            if(usability.isVetoed()) {
                return new InteractionOutcome.Denied(InteractionVeto.readonly(usability));
            }
            final Consent validity = handle.validity(proposedValue);
            if(validity.isVetoed()) {
                return new InteractionOutcome.Denied(InteractionVeto.invalid(validity));
            }
            handle.validateAndSet(proposedValue, onVeto -> {});
            return new InteractionOutcome.Single(target);
        }
        throw new IllegalArgumentException("write() is supported for property members only, but the member is: " + member);
    }

    /**
     * Checked validation of a proposed value for this property: the value-validity
     * consent, without committing.  This is the validity step of {@link #write}
     * factored out on its own, so a form can validate-as-you-edit without setting.
     *
     * <p>
     *     Value-validity only - visibility and usability are separate concerns
     *     ({@link #visibility()} and {@link #usability()}), exactly as {@link #write}
     *     treats them as distinct steps.  A veto is returned as a {@link Consent},
     *     never thrown.
     * </p>
     *
     * @param proposedValue the value to validate, as a {@link ManagedObject}
     * @return the validity consent for the proposed value
     * @throws IllegalArgumentException if the member is not a property (an API misuse, distinct from a consent veto)
     */
    public Consent validate(final ManagedObject proposedValue) {
        if(member instanceof OneToOneAssociation prop) {
            return propertyHandle(prop).validity(proposedValue);
        }
        throw new IllegalArgumentException("validate() is supported for property members only, but the member is: " + member);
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

    /**
     * The default value for this property (eg. to pre-fill a new instance).
     *
     * <p>
     *     Delegates to the metamodel handle, which evaluates the visibility of
     *     the member in this context.  A consent veto, or a property with no
     *     default, maps to {@link Optional#empty()} - this does not throw.
     * </p>
     *
     * @return the default value, or empty if the member is hidden or has no default
     * @throws IllegalArgumentException if the member is not a property (an API misuse, distinct from a consent veto)
     */
    public Optional<ManagedObject> defaultValue() {
        if(member instanceof OneToOneAssociation prop) {
            return propertyHandle(prop).getDefault(onVeto -> {});
        }
        throw new IllegalArgumentException("defaultValue() is supported for property members only, but the member is: " + member);
    }

    /**
     * Autocomplete suggestions for this property, for the given search argument.
     *
     * <p>
     *     Delegates to the metamodel handle, which evaluates the visibility of
     *     the member in this context.  A consent veto - or a property that does
     *     not support autocomplete - maps to an empty {@link Can}; this does not
     *     throw.
     * </p>
     *
     * @param searchArg the search argument (may be null)
     * @return the suggestions, or empty if the member is hidden or has none
     * @throws IllegalArgumentException if the member is not a property (an API misuse, distinct from a consent veto)
     */
    public Can<ManagedObject> autoComplete(final String searchArg) {
        if(member instanceof OneToOneAssociation prop) {
            if(!prop.hasAutoComplete()) {
                return Can.empty();
            }
            return propertyHandle(prop).getAutoComplete(searchArg, onVeto -> {});
        }
        throw new IllegalArgumentException("autoComplete() is supported for property members only, but the member is: " + member);
    }

    // -- HANDLE CONSTRUCTION

    private PropertyHandle propertyHandle(final OneToOneAssociation prop) {
        return new PropertyHandle(target, prop, context.initiatedBy(), context.where());
    }

    private CollectionHandle collectionHandle(final OneToManyAssociation coll) {
        return new CollectionHandle(target, coll, context.initiatedBy(), context.where());
    }

}
