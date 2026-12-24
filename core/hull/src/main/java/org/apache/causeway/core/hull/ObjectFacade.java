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

import org.apache.causeway.applib.services.bookmark.Bookmark;
import org.apache.causeway.applib.services.bookmark.BookmarkService;
import org.apache.causeway.commons.collections.Can;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.objectmanager.ObjectManager;
import org.apache.causeway.core.metamodel.spec.feature.ObjectAction;
import org.apache.causeway.core.metamodel.spec.feature.ObjectMember;

/**
 * A facade over a resolved domain object: the client-agnostic entry point that
 * composes the hull's checked operations - bookmark resolution, member access
 * and action invocation - into one place, so that clients do not restate the
 * resolution + consent + invocation sequence at every callsite (CAUSEWAY-4086).
 *
 * <h2>Why</h2>
 *
 * The hull landed the individual operations - {@link ObjectResolution} (resolve +
 * object visibility), {@link MemberAccess} (checked member read/write),
 * {@link ActionInvocationPipeline} (checked action invocation) - but a client still
 * had to wire them together itself.  {@code ObjectFacade} is the facade-first
 * shape: given a resolved object, it exposes the checked operations directly, and
 * a denial is always a returned {@link InteractionOutcome}, never a throw.
 *
 * <h2>Object-level visibility</h2>
 *
 * {@link #resolve} enforces object-level visibility (CAUSEWAY-4050): it returns
 * empty for a stale or invisible bookmark, so existence is not disclosed.  The
 * member and action operations evaluate <i>member-level</i> consent in the
 * per-call {@link MemberAccessContext}; they do not re-check object-level
 * visibility (the object was already resolved as visible), mirroring
 * {@link ActionInvocationPipeline}, for which object-level visibility is the
 * caller's responsibility.
 *
 * <h2>Scope</h2>
 *
 * This is the first slice: member read/write, action invocation and the
 * resolution entry point, composing the landed operations.  A denied outcome maps
 * to a client-agnostic {@link InteractionError} via {@link InteractionError#from}.
 *
 * @see MemberAccess
 * @see ActionInvocationPipeline
 * @see ObjectResolution
 */
public record ObjectFacade(
        ManagedObject managedObject) {

    /**
     * A facade over an already-resolved managed object.
     */
    public static ObjectFacade of(final ManagedObject managedObject) {
        return new ObjectFacade(managedObject);
    }

    /**
     * Resolves the facade for the given {@code bookmark}, enforcing object-level
     * visibility (CAUSEWAY-4050).
     *
     * @return the facade, or empty if the bookmark is stale (the object no longer
     *         exists) or the object is not visible; in both cases the result is
     *         empty, so existence is not disclosed.
     */
    public static Optional<ObjectFacade> resolve(
            final BookmarkService bookmarkService,
            final ObjectManager objectManager,
            final Bookmark bookmark,
            final MemberAccessContext context) {
        return ObjectResolution.resolveManagedObject(
                        bookmarkService, objectManager, bookmark, context.initiatedBy())
                .map(ObjectFacade::of);
    }

    /**
     * Checked read of a member (a property or a collection): delegates to
     * {@link MemberAccess#read()}.  A veto is an {@link InteractionOutcome.Denied},
     * never a throw.
     */
    public InteractionOutcome read(final ObjectMember member, final MemberAccessContext context) {
        return new MemberAccess(managedObject, member, context).read();
    }

    /**
     * Checked write of a property: delegates to {@link MemberAccess#write}.  A veto
     * is an {@link InteractionOutcome.Denied}, never a throw.
     */
    public InteractionOutcome write(
            final ObjectMember member,
            final ManagedObject proposedValue,
            final MemberAccessContext context) {
        return new MemberAccess(managedObject, member, context).write(proposedValue);
    }

    /**
     * Checked invocation of an action: delegates to
     * {@link ActionInvocationPipeline#execute}.  Object-level visibility is the
     * caller's responsibility (it is enforced by {@link #resolve}), as it is for the
     * pipeline.
     */
    public InteractionOutcome invoke(
            final ObjectAction action,
            final Can<ManagedObject> arguments,
            final MemberAccessContext context) {
        return ActionInvocationPipeline.execute(
                ActionInvocationPipeline.negotiate(managedObject, action, context, arguments));
    }

}