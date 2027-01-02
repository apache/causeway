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
import org.apache.causeway.core.metamodel.consent.InteractionInitiatedBy;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.object.MmVisibilityUtils;
import org.apache.causeway.core.metamodel.objectmanager.ObjectManager;
import org.apache.causeway.core.metamodel.spec.ObjectSpecification;

import lombok.experimental.UtilityClass;

/**
 * Hull abstraction for resolving domain objects, shared by all Causeway clients
 * (the GraphQL, RestfulObjects and Wicket viewers, and the WrapperFactory).
 *
 * <h2>Why</h2>
 * Before this abstraction, each client re-implemented the same two concerns, and had to be
 * patched separately each time the semantics changed:
 * <ol>
 * <li><i>Resolution</i> - obtaining the domain object (pojo or {@link ManagedObject}) for a
 * bookmark / id / ref.</li>
 * <li><i>Object-level visibility</i> - CAUSEWAY-4050: enforcing that hidden, removed or
 * transient instances are not disclosed.  An invisible object is represented as "empty", so
 * that callers cannot distinguish it from a nonexisting object (avoiding disclosure of
 * existence).  This mirrors the member-level enforcement applied elsewhere.</li>
 * </ol>
 *
 * <h2>Interaction context</h2>
 * The {@link InteractionInitiatedBy} argument determines whether visibility is enforced:
 * only {@link InteractionInitiatedBy#USER} enforces it; {@code FRAMEWORK} and
 * {@code PASS_THROUGH} skip enforcement.  Client code that acts on behalf of a user
 * <b>must</b> pass {@code USER}, otherwise object-level visibility is silently bypassed.
 * Centralizing the check here makes the intended context explicit and auditable, instead of
 * being scattered (and occasionally inconsistent) across clients.
 *
 * @see MmVisibilityUtils
 * @see InteractionInitiatedBy
 */
@UtilityClass
public final class ObjectResolution {

    /**
     * Enforces object-level visibility on a resolved pojo.
     *
     * @return {@code true} if the object is visible for the given {@code initiatedBy};
     *         an invisible (hidden, removed or transient) object yields {@code false}, so
     *         that it is indistinguishable from a nonexisting object.
     */
    public static boolean isObjectVisible(
            final ObjectManager objectManager,
            final Object pojo,
            final InteractionInitiatedBy initiatedBy) {
        return MmVisibilityUtils.isVisible(
                objectManager.adapt(pojo),
                initiatedBy);
    }

    /**
     * Enforces object-level visibility on an already-adapted {@link ManagedObject}.
     */
    public static boolean isObjectVisible(
            final ObjectManager objectManager,
            final ManagedObject managedObject,
            final InteractionInitiatedBy initiatedBy) {
        return MmVisibilityUtils.isVisible(
                managedObject,
                initiatedBy);
    }

    /**
     * Enforces object-level visibility on an already-adapted {@link ManagedObject},
     * without requiring an {@link ObjectManager}: the check operates on the managed
     * object alone.  Convenience for clients that already hold the
     * {@link ManagedObject} (eg. the Wicket viewer's {@code UiObject.isVisible()}).
     */
    public static boolean isObjectVisible(
            final ManagedObject managedObject,
            final InteractionInitiatedBy initiatedBy) {
        return MmVisibilityUtils.isVisible(
                managedObject,
                initiatedBy);
    }

    /**
     * Resolves the {@link ManagedObject} for the given {@code bookmark}, enforcing object-level
     * visibility (CAUSEWAY-4050).
     *
     * @return the visible {@link ManagedObject}, or empty if the bookmark is stale (the object
     *         no longer exists) or the object is not visible; in both cases the result is
     *         empty, so existence is not disclosed.
     */
    public static Optional<ManagedObject> resolveManagedObject(
            final BookmarkService bookmarkService,
            final ObjectManager objectManager,
            final Bookmark bookmark,
            final InteractionInitiatedBy initiatedBy) {
        return bookmarkService.lookup(bookmark)
                .map(objectManager::adapt)
                .filter(managedObject -> isObjectVisible(
                        objectManager, managedObject, initiatedBy));
    }

    /**
     * The shared "resolution core" for a candidate domain-object pojo: filters it by
     * declared-type compatibility, then by object-level visibility (CAUSEWAY-4050).
     * <p>
     * Returns empty rather than throwing, so that a nonexisting, incompatible or invisible
     * object is indistinguishable to the caller (avoiding disclosure of existence).
     *
     * @param pojoOrNull the candidate pojo; may be null, eg for a stale 'ref' in the execution context
     */
    public static Optional<Object> pojoIfCompatibleAndVisible(
            final ObjectManager objectManager,
            final ObjectSpecification declaredType,
            final Object pojoOrNull,
            final InteractionInitiatedBy initiatedBy) {
        return Optional.ofNullable(pojoOrNull)
                .filter(declaredType::isPojoCompatible)
                .filter(candidate -> isObjectVisible(objectManager, candidate, initiatedBy));
    }

    /**
     * Resolves the pojo for the given {@code bookmark}, enforcing object-level visibility only
     * (CAUSEWAY-4050), with no declared-type compatibility check.
     * Use {@link #resolvePojo(BookmarkService, ObjectManager, Bookmark, ObjectSpecification, InteractionInitiatedBy)}
     * when the resolved object must also be compatible with a declared type.
     *
     * @return the visible pojo, or empty if the bookmark is stale (the object no longer exists)
     *         or the object is not visible; in both cases the result is empty, so existence is
     *         not disclosed.
     */
    public static Optional<Object> resolvePojo(
            final BookmarkService bookmarkService,
            final ObjectManager objectManager,
            final Bookmark bookmark,
            final InteractionInitiatedBy initiatedBy) {
        return bookmarkService.lookup(bookmark)
                .filter(candidate -> isObjectVisible(objectManager, candidate, initiatedBy));
    }

    /**
     * Resolves the pojo for the given {@code bookmark} through the shared resolution core
     * ({@link #pojoIfCompatibleAndVisible}), enforcing declared-type compatibility and
     * object-level visibility (CAUSEWAY-4050).
     *
     * @return the visible, compatible pojo, or empty if the bookmark is stale, the object is
     *         not compatible with the declared type, or the object is not visible; in all
     *         cases the result is empty, so existence is not disclosed.
     */
    public static Optional<Object> resolvePojo(
            final BookmarkService bookmarkService,
            final ObjectManager objectManager,
            final Bookmark bookmark,
            final ObjectSpecification declaredType,
            final InteractionInitiatedBy initiatedBy) {
        return bookmarkService.lookup(bookmark)
                .flatMap(candidate -> pojoIfCompatibleAndVisible(
                        objectManager, declaredType, candidate, initiatedBy));
    }

}
