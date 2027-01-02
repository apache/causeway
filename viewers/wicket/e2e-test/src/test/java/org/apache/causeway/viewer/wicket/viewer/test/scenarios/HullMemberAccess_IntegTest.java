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
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import org.apache.causeway.applib.services.bookmark.Bookmark;
import org.apache.causeway.core.hull.InteractionOutcome;
import org.apache.causeway.core.hull.MemberAccess;
import org.apache.causeway.core.hull.MemberAccessContext;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.viewer.wicket.viewer.test.Abstract_IntegTest;
import org.apache.causeway.viewer.wicket.viewer.test.domain.dom.Archive;
import org.apache.causeway.viewer.wicket.viewer.test.domain.dom.ArchiveEntry;

/**
 * Pins the hull {@link MemberAccess} checked access operations ({@code read()}, {@code write()},
 * {@code choices()}) added in CAUSEWAY-4086 phase 6, against the {@link Archive} fixture.
 *
 * <p>
 *     The hull now carries its own harness ({@code MemberAccess_forHullTest} in {@code core/hull}),
 *     which pins the consent/veto behaviour against a persistence-free domain.  This e2e test
 *     complements it: it pins the operations against a fully-booted viewer context, where a
 *     booted metamodel, a domain with hidden / editable / read-only members, and transactional
 *     and persistence boundaries are all to hand - notably the write-success-and-persists case,
 *     which the hull harness deliberately leaves to a persistence context.  The key behaviour
 *     pinned: {@code read()} and {@code write()} return an
 *     {@link InteractionOutcome}, and a consent veto is an {@link InteractionOutcome.Denied}
 *     (never a throw); a member type the operation does not support is an
 *     {@link IllegalArgumentException} (an API misuse, distinct from a veto).
 * </p>
 *
 * <p>
 *     The {@link InteractionOutcome.Multiple} (collection) case is pinned via the
 *     {@code entries} collection on the {@link Archive} fixture.
 * </p>
 */
class HullMemberAccess_IntegTest extends Abstract_IntegTest {

    // member ids on the Archive fixture: label (editable), content (read-only),
    // secretNote (hidden via hideSecretNote()), internalCode (hidden via annotation);
    // actions: rename, merge, seal.

    @Test
    void read_visible_property_returns_single() {
        run(() -> {
            var archive = archiveRepository.create("Public Archive", "Visible content", false);
            var mo = metaModelContext.getObjectManager().adapt(archive);
            var prop = mo.objSpec().getProperty("label").orElseThrow();
            var memberAccess = new MemberAccess(mo, prop, MemberAccessContext.forUser());
            var single = assertInstanceOf(InteractionOutcome.Single.class, memberAccess.read());
            assertEquals("Public Archive", single.element().getPojo());
        });
    }

    @Test
    void read_valueless_property_returns_empty() {
        run(() -> {
            var archive = archiveRepository.create("Public Archive", null, false);
            var mo = metaModelContext.getObjectManager().adapt(archive);
            var prop = mo.objSpec().getProperty("content").orElseThrow();
            var memberAccess = new MemberAccess(mo, prop, MemberAccessContext.forUser());
            var empty = assertInstanceOf(InteractionOutcome.Empty.class, memberAccess.read());
            assertNotNull(empty.objSpec(), "the empty outcome carries the expected value type");
        });
    }

    @Test
    void read_collection_returns_multiple() {
        run(() -> {
            // the collection is empty; a collection member must read as
            // InteractionOutcome.Multiple (not Single/Empty/Denied)
            var archive = archiveRepository.create("Public Archive", "Visible content", false);
            var mo = metaModelContext.getObjectManager().adapt(archive);
            var coll = mo.objSpec().getCollection("entries").orElseThrow();
            var memberAccess = new MemberAccess(mo, coll, MemberAccessContext.forUser());
            assertInstanceOf(InteractionOutcome.Multiple.class, memberAccess.read());
        });
    }

    @Test
    void read_collection_excludes_elements_hidden_from_the_user() {
        run(() -> {
            var archive = archiveRepository.createWithEntries(
                    "Public Archive", "Visible content", false,
                    List.of(
                            new ArchiveEntry(BigDecimal.TEN, new BigDecimal("1000"), false),
                            new ArchiveEntry(new BigDecimal("20"), new BigDecimal("2000"), false),
                            new ArchiveEntry(new BigDecimal("1000"), new BigDecimal("9999"), true)));
            var mo = metaModelContext.getObjectManager().adapt(archive);
            var coll = mo.objSpec().getCollection("entries").orElseThrow();

            // USER-initiated: the entry hidden from the user is excluded
            var userOutcome = assertInstanceOf(InteractionOutcome.Multiple.class,
                    new MemberAccess(mo, coll, MemberAccessContext.forUser()).read());
            assertEquals(2, userOutcome.elements().size(),
                    "the entry hidden from the user is excluded");

            // FRAMEWORK-initiated: always authorized by contract, unaffected
            var frameworkOutcome = assertInstanceOf(InteractionOutcome.Multiple.class,
                    new MemberAccess(mo, coll, MemberAccessContext.forFramework()).read());
            assertEquals(3, frameworkOutcome.elements().size(),
                    "a framework-initiated read is unaffected");
        });
    }

    @Test
    void read_hidden_property_returns_denied() {
        run(() -> {
            var archive = archiveRepository.create("Public Archive", "Visible content", false);
            var mo = metaModelContext.getObjectManager().adapt(archive);
            var prop = mo.objSpec().getProperty("secretNote").orElseThrow();
            var memberAccess = new MemberAccess(mo, prop, MemberAccessContext.forUser());
            assertInstanceOf(InteractionOutcome.Denied.class, memberAccess.read());
        });
    }

    @Test
    void write_editable_property_succeeds_and_persists() {
        Bookmark bookmark = call(() -> {
            var archive = archiveRepository.create("Public Archive", "Visible content", false);
            var mo = metaModelContext.getObjectManager().adapt(archive);
            var prop = mo.objSpec().getProperty("label").orElseThrow();
            var memberAccess = new MemberAccess(mo, prop, MemberAccessContext.forUser());
            var proposed = ManagedObject.adaptProperty(prop, "Renamed By Hull");
            assertInstanceOf(InteractionOutcome.Single.class, memberAccess.write(proposed));
            return bookmarkService.bookmarkFor(archive).orElseThrow();
        });
        String persisted = call(() -> bookmarkService.lookup(bookmark, Archive.class).orElseThrow().getLabel());
        assertEquals("Renamed By Hull", persisted);
    }

    @Test
    void write_hidden_property_returns_denied() {
        run(() -> {
            var archive = archiveRepository.create("Public Archive", "Visible content", false);
            var mo = metaModelContext.getObjectManager().adapt(archive);
            var prop = mo.objSpec().getProperty("secretNote").orElseThrow();
            var memberAccess = new MemberAccess(mo, prop, MemberAccessContext.forUser());
            var proposed = ManagedObject.adaptProperty(prop, "whatever");
            assertInstanceOf(InteractionOutcome.Denied.class, memberAccess.write(proposed));
        });
    }

    @Test
    void write_readonly_property_returns_denied() {
        run(() -> {
            var archive = archiveRepository.create("Public Archive", "Visible content", false);
            var mo = metaModelContext.getObjectManager().adapt(archive);
            var prop = mo.objSpec().getProperty("content").orElseThrow();
            var memberAccess = new MemberAccess(mo, prop, MemberAccessContext.forUser());
            var proposed = ManagedObject.adaptProperty(prop, "changed");
            assertInstanceOf(InteractionOutcome.Denied.class, memberAccess.write(proposed));
        });
    }

    @Test
    void choices_returns_empty_when_none_or_hidden() {
        run(() -> {
            var archive = archiveRepository.create("Public Archive", "Visible content", false);
            var mo = metaModelContext.getObjectManager().adapt(archive);
            var prop = mo.objSpec().getProperty("label").orElseThrow();
            var memberAccess = new MemberAccess(mo, prop, MemberAccessContext.forUser());
            assertTrue(memberAccess.choices().isEmpty(), "a property without choices yields an empty Can");
            var hiddenProp = mo.objSpec().getProperty("secretNote").orElseThrow();
            var hiddenAccess = new MemberAccess(mo, hiddenProp, MemberAccessContext.forUser());
            assertTrue(hiddenAccess.choices().isEmpty(), "choices of a hidden member yield an empty Can");
        });
    }

    @Test
    void default_value_and_auto_complete_are_checked() {
        run(() -> {
            var archive = archiveRepository.create("Public Archive", "Visible content", false);
            var mo = metaModelContext.getObjectManager().adapt(archive);
            // a hidden member: the veto maps to an empty result, not a throw
            var secret = mo.objSpec().getProperty("secretNote").orElseThrow();
            var secretAccess = new MemberAccess(mo, secret, MemberAccessContext.forUser());
            assertTrue(secretAccess.defaultValue().isEmpty(), "a hidden member discloses no default");
            assertTrue(secretAccess.autoComplete("a").isEmpty(), "a hidden member discloses no autocomplete");
            // a visible member without autocomplete: empty too
            var label = mo.objSpec().getProperty("label").orElseThrow();
            var labelAccess = new MemberAccess(mo, label, MemberAccessContext.forUser());
            assertTrue(labelAccess.autoComplete("a").isEmpty(), "a member without autocomplete yields an empty Can");
        });
    }

    @Test
    void default_value_and_auto_complete_on_unsupported_member_throw() {
        run(() -> {
            var archive = archiveRepository.create("Public Archive", "Visible content", false);
            var mo = metaModelContext.getObjectManager().adapt(archive);
            var action = mo.objSpec().getAction("seal").orElseThrow();
            var memberAccess = new MemberAccess(mo, action, MemberAccessContext.forUser());
            assertThrows(IllegalArgumentException.class, memberAccess::defaultValue);
            assertThrows(IllegalArgumentException.class, () -> memberAccess.autoComplete(""));
        });
    }

    @Test
    void operations_on_unsupported_member_throw_illegal_argument() {
        run(() -> {
            var archive = archiveRepository.create("Public Archive", "Visible content", false);
            var mo = metaModelContext.getObjectManager().adapt(archive);
            var action = mo.objSpec().getAction("seal").orElseThrow();
            var memberAccess = new MemberAccess(mo, action, MemberAccessContext.forUser());
            assertThrows(IllegalArgumentException.class, memberAccess::read);
            assertThrows(IllegalArgumentException.class, () -> memberAccess.write(null));
            assertThrows(IllegalArgumentException.class, memberAccess::choices);
        });
    }

}
