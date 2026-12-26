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

package org.apache.causeway.viewer.wicket.viewer.test.scenarios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import org.springframework.transaction.annotation.Propagation;

import org.apache.causeway.applib.exceptions.unrecoverable.ObjectNotFoundException;
import org.apache.causeway.applib.services.bookmark.Bookmark;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.feature.ObjectMember;
import org.apache.causeway.viewer.wicket.model.models.interaction.BookmarkedObjectWkt;
import org.apache.causeway.viewer.wicket.model.util.PageParameterUtils;
import org.apache.causeway.viewer.wicket.viewer.test.Abstract_IntegTest;
import org.apache.causeway.viewer.wicket.viewer.test.domain.dom.Archive;

/**
 * Scenario tests pinning the Wicket viewer behaviour with respect to object
 * resolution (CAUSEWAY-4086 phase 5).
 *
 * <p>
 *     The {@code Archive} fixture declares a {@code hidden()} method, which
 *     installs a {@code HiddenObjectFacet} on the type (object-level visibility,
 *     CAUSEWAY-4050).  The Wicket viewer enforces object-level visibility at
 *     page priming: {@code DomainObjectPage.primeForRendering} checks
 *     {@code UiObjectWkt.isVisible()} and throws an
 *     {@link ObjectMember.AuthorizationException}, whose opaque message
 *     does not disclose whether the object exists or is hidden.
 *     A stale bookmark yields an {@link ObjectNotFoundException}.
 * </p>
 *
 * <p>
 *     Security addition (analysis finding S1, landed after sign-off, in the
 *     manner of the RO viewer phase-4 addition): object-level visibility is
 *     enforced at the resolution chokepoint - {@code BookmarkedObjectWkt.managedObject()}
 *     checks via hull {@code ObjectResolution.isObjectVisible(mo, USER)} and fails
 *     closed - so every consumer of the bookmarked-object model, not only
 *     DomainObjectPage priming, is refused an invisible object.
 *     {@code hidden_archive_is_not_resolvable} pins the resolution-level
 *     enforcement directly; the page-level test pins the observable outcome.
 *     The page-priming check remains in place as defence in depth.
 * </p>
 */
class ObjectResolution_IntegTest extends Abstract_IntegTest {

    @Test
    void visible_archive_is_rendered() {

        // given
        Bookmark bookmark = call(() -> {
            var archive = archiveRepository.create("Public Archive", "Visible content", false);
            return bookmarkService.bookmarkFor(archive).orElseThrow();
        });

        // when / then
        run(() -> {
            wktTester.startDomainObjectPage(PageParameterUtils.createPageParametersForBookmark(bookmark));
            wktTester.assertPageTitle("Public Archive");
            wktTester.assertHtmlContains("Public Archive");
            wktTester.assertHtmlContains("Visible content");
        });
    }

    @Test
    void hidden_archive_is_not_rendered() {

        // given - an archive whose hidden() returns true (CAUSEWAY-4050 object-level hiding)
        Bookmark bookmark = call(() -> {
            var archive = archiveRepository.create("Confidential Archive", "Confidential content", true);
            return bookmarkService.bookmarkFor(archive).orElseThrow();
        });

        // when / then - the page refuses to render it, with an opaque error;
        // the hidden instance is not disclosed
        assertThrows(ObjectMember.AuthorizationException.class, () -> {
            run(() -> {
                wktTester.startDomainObjectPage(PageParameterUtils.createPageParametersForBookmark(bookmark));
            });
        });
    }

    @Test
    void visible_archive_is_resolvable() {

        // given
        Bookmark bookmark = call(() -> {
            var archive = archiveRepository.create("Public Archive", "Visible content", false);
            return bookmarkService.bookmarkFor(archive).orElseThrow();
        });

        // when / then - the resolution path serves a visible object;
        // note: getPojo() on a bookmarked entity reassesses the entity state, so it
        // runs within the transactional boundary as well
        String label = call(() -> {
            ManagedObject managedObject = BookmarkedObjectWkt.ofBookmark(bookmark).managedObject();
            return ((Archive)managedObject.getPojo()).getLabel();
        });
        assertEquals("Public Archive", label);
    }

    @Test
    void hidden_archive_is_not_resolvable() {

        // given - an archive whose hidden() returns true (CAUSEWAY-4050 object-level hiding)
        Bookmark bookmark = call(() -> {
            var archive = archiveRepository.create("Confidential Archive", "Confidential content", true);
            return bookmarkService.bookmarkFor(archive).orElseThrow();
        });

        // when / then - resolution itself fails closed: every consumer of the
        // bookmarked-object model (not only DomainObjectPage priming) is refused
        // an invisible object - the S1 gap, closed at the resolution chokepoint
        assertThrows(ObjectMember.AuthorizationException.class, () -> call(() ->
                BookmarkedObjectWkt.ofBookmark(bookmark).managedObject()));
    }

    @Test
    void stale_bookmark_yields_object_not_found() {

        // given
        Bookmark bookmark = call(() -> {
            var archive = archiveRepository.create("Stale Archive", "Stale content", false);
            return bookmarkService.bookmarkFor(archive).orElseThrow();
        });
        transactionService.runTransactional(Propagation.REQUIRES_NEW, () -> {
            archiveRepository.removeAll();
        }).ifFailureFail();

        // when / then - a stale bookmark yields the same opaque outcome as a nonexisting object
        assertThrows(ObjectNotFoundException.class, () -> {
            run(() -> {
                wktTester.startDomainObjectPage(PageParameterUtils.createPageParametersForBookmark(bookmark));
            });
        });
    }

}
