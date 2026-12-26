package org.apache.causeway.core.hull;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.mmtestsupport.MetaModelContext_forTesting;

/**
 * Pins the hull {@link MemberAccess} checked access operations against a small,
 * persistence-free domain ({@link HullTestDomain}), bootstrapped via
 * {@link MetaModelContext_forTesting} - no Spring, no database.
 *
 * <p>
 *     This is the hull's own test harness: until now the operations were pinned only
 *     indirectly, by the Wicket e2e {@code HullMemberAccess_IntegTest} (CAUSEWAY-4086).
 *     The key behaviour pinned: {@code read()} and {@code write()} return an
 *     {@link InteractionOutcome}, and a consent veto is an {@link InteractionOutcome.Denied}
 *     (never a throw); a member type the operation does not support is an
 *     {@link IllegalArgumentException} (an API misuse, distinct from a veto).
 * </p>
 *
 * <p>
 *     The write-success-and-persists case is deliberately not pinned here: it needs a
 *     persistence context, and is covered by the Wicket e2e test.  The write veto cases
 *     (hidden, read-only) are pinned here, as they are pure consent checks.
 * </p>
 */
class MemberAccess_forHullTest {

    private MetaModelContext_forTesting mmc;

    @BeforeEach
    void setUp() {
        mmc = MetaModelContext_forTesting.builder()
                        .memberExecutor(new MemberExecutorService_forHullTest())
                        .build();
    }

    private ManagedObject managed(final HullTestDomain domain) {
        return mmc.getObjectManager().adapt(domain);
    }

    @Test
    void read_visible_property_returns_single() {
        var mo = managed(new HullTestDomain());
        var prop = mo.objSpec().getProperty("label").orElseThrow();
        var single = assertInstanceOf(InteractionOutcome.Single.class,
                new MemberAccess(mo, prop, MemberAccessContext.forUser()).read());
        assertEquals("initial-label", single.element().getPojo());
    }

    @Test
    void read_valueless_property_returns_empty() {
        var mo = managed(new HullTestDomain());   // content is null
        var prop = mo.objSpec().getProperty("content").orElseThrow();
        var empty = assertInstanceOf(InteractionOutcome.Empty.class,
                new MemberAccess(mo, prop, MemberAccessContext.forUser()).read());
        assertNotNull(empty.objSpec(), "the empty outcome carries the expected value type");
    }

    @Test
    void read_collection_returns_multiple() {
        // the collection is empty; a collection member must still read as Multiple
        var mo = managed(new HullTestDomain());
        var coll = mo.objSpec().getCollection("entries").orElseThrow();
        assertInstanceOf(InteractionOutcome.Multiple.class,
                new MemberAccess(mo, coll, MemberAccessContext.forUser()).read());
    }

    @Test
    void read_collection_excludes_elements_hidden_from_the_user() {
        var domain = new HullTestDomain();
        domain.addEntry(new HullTestEntry("Visible A", false));
        domain.addEntry(new HullTestEntry("Visible B", false));
        domain.addEntry(new HullTestEntry("Hidden C", true));
        var mo = managed(domain);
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
    }

    @Test
    void read_hidden_property_returns_denied() {
        var mo = managed(new HullTestDomain());
        var prop = mo.objSpec().getProperty("secretNote").orElseThrow();
        assertInstanceOf(InteractionOutcome.Denied.class,
                new MemberAccess(mo, prop, MemberAccessContext.forUser()).read());
    }

    @Test
    void write_hidden_property_returns_denied() {
        var mo = managed(new HullTestDomain());
        var prop = mo.objSpec().getProperty("secretNote").orElseThrow();
        var proposed = ManagedObject.adaptProperty(prop, "whatever");
        assertInstanceOf(InteractionOutcome.Denied.class,
                new MemberAccess(mo, prop, MemberAccessContext.forUser()).write(proposed));
    }

    @Test
    void write_readonly_property_returns_denied() {
        var mo = managed(new HullTestDomain());
        var prop = mo.objSpec().getProperty("content").orElseThrow();
        var proposed = ManagedObject.adaptProperty(prop, "changed");
        assertInstanceOf(InteractionOutcome.Denied.class,
                new MemberAccess(mo, prop, MemberAccessContext.forUser()).write(proposed));
    }

    @Test
    void choices_returns_empty_when_none_or_hidden() {
        var mo = managed(new HullTestDomain());
        var prop = mo.objSpec().getProperty("label").orElseThrow();
        assertTrue(new MemberAccess(mo, prop, MemberAccessContext.forUser()).choices().isEmpty(),
                "a property without choices yields an empty Can");
        var hiddenProp = mo.objSpec().getProperty("secretNote").orElseThrow();
        assertTrue(new MemberAccess(mo, hiddenProp, MemberAccessContext.forUser()).choices().isEmpty(),
                "choices of a hidden member yield an empty Can");
    }

    @Test
    void default_value_and_auto_complete_are_checked() {
        var mo = managed(new HullTestDomain());
        // a hidden member: the veto maps to an empty result, not a throw
        var secret = mo.objSpec().getProperty("secretNote").orElseThrow();
        var secretAccess = new MemberAccess(mo, secret, MemberAccessContext.forUser());
        assertTrue(secretAccess.defaultValue().isEmpty(), "a hidden member discloses no default");
        assertTrue(secretAccess.autoComplete("a").isEmpty(), "a hidden member discloses no autocomplete");
        // a visible member without autocomplete: empty too
        var label = mo.objSpec().getProperty("label").orElseThrow();
        var labelAccess = new MemberAccess(mo, label, MemberAccessContext.forUser());
        assertTrue(labelAccess.autoComplete("a").isEmpty(), "a member without autocomplete yields an empty Can");
    }

    @Test
    void read_on_action_member_throws_illegal_argument() {
        var mo = managed(new HullTestDomain());
        var action = mo.objSpec().getAction("ping").orElseThrow();
        assertThrows(IllegalArgumentException.class,
                () -> new MemberAccess(mo, action, MemberAccessContext.forUser()).read(),
                "read() is supported for property and collection members only");
    }

    @Test
    void choices_on_collection_member_throws_illegal_argument() {
        var mo = managed(new HullTestDomain());
        var coll = mo.objSpec().getCollection("entries").orElseThrow();
        assertThrows(IllegalArgumentException.class,
                () -> new MemberAccess(mo, coll, MemberAccessContext.forUser()).choices(),
                "choices() is supported for property members only");
    }

    @Test
    void validate_visible_property_with_valid_value_is_not_vetoed() {
        var mo = managed(new HullTestDomain());
        var prop = mo.objSpec().getProperty("label").orElseThrow();
        var proposed = ManagedObject.adaptProperty(prop, "a-valid-label");
        var consent = new MemberAccess(mo, prop, MemberAccessContext.forUser()).validate(proposed);
        assertFalse(consent.isVetoed(), "a valid value validates without a veto");
    }

    @Test
    void validate_on_collection_member_throws_illegal_argument() {
        var mo = managed(new HullTestDomain());
        var coll = mo.objSpec().getCollection("entries").orElseThrow();
        var labelProp = mo.objSpec().getProperty("label").orElseThrow();
        var proposed = ManagedObject.adaptProperty(labelProp, "x");
        assertThrows(IllegalArgumentException.class,
                () -> new MemberAccess(mo, coll, MemberAccessContext.forUser()).validate(proposed),
                "validate() is supported for property members only");
    }
}