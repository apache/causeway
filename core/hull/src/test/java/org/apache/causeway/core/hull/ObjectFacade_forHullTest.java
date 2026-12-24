package org.apache.causeway.core.hull;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.apache.causeway.core.metamodel.consent.Consent;
import org.apache.causeway.core.metamodel.interactions.managed.InteractionVeto;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.mmtestsupport.MetaModelContext_forTesting;

/**
 * Pins the hull {@link ObjectFacade} first slice: the composition of checked
 * member read/write over an already-resolved object, and the veto-to-
 * {@link InteractionError} mapping.
 *
 * <p>
 *     Bootstrapped via {@link MetaModelContext_forTesting} - no Spring, no database -
 *     against the same persistence-free domain as {@code MemberAccess_forHullTest}.
 * </p>
 *
 * <p>
 *     Action invocation ({@link ObjectFacade#invoke}) and bookmark resolution
 *     ({@link ObjectFacade#resolve}) are not pinned here: invocation needs a member
 *     executor / persistence context, and resolution needs a {@code BookmarkService},
 *     neither of which the hull harness provides; both are pinned by the client e2e
 *     tests, in the manner of the write-success path (see
 *     {@code MemberAccess_forHullTest}).
 * </p>
 */
class ObjectFacade_forHullTest {

    private MetaModelContext_forTesting mmc;
    private ObjectFacade facade;

    @BeforeEach
    void setUp() {
        mmc = MetaModelContext_forTesting.builder()
                        .memberExecutor(new MemberExecutorService_forHullTest())
                        .build();
        var domain = new HullTestDomain();
        facade = ObjectFacade.of(mmc.getObjectManager().adapt(domain));
    }

    @Test
    void read_visible_property_returns_single() {
        var prop = facade.managedObject().objSpec().getProperty("label").orElseThrow();
        var single = assertInstanceOf(InteractionOutcome.Single.class,
                facade.read(prop, MemberAccessContext.forUser()));
        assertEquals("initial-label", single.element().getPojo());
    }

    @Test
    void read_hidden_property_returns_denied_mapped_to_hidden_error() {
        var prop = facade.managedObject().objSpec().getProperty("secretNote").orElseThrow();
        var denied = assertInstanceOf(InteractionOutcome.Denied.class,
                facade.read(prop, MemberAccessContext.forUser()));
        assertInstanceOf(InteractionError.Hidden.class, InteractionError.from(prop, denied),
                "a hidden member maps to a Hidden error");
    }

    @Test
    void write_readonly_property_returns_denied_mapped_to_disabled_error() {
        var prop = facade.managedObject().objSpec().getProperty("content").orElseThrow();
        var proposedValue = mmc.getObjectManager().adapt("new content");
        var denied = assertInstanceOf(InteractionOutcome.Denied.class,
                facade.write(prop, proposedValue, MemberAccessContext.forUser()));
        assertInstanceOf(InteractionError.Disabled.class, InteractionError.from(prop, denied),
                "a read-only member maps to a Disabled error");
    }

    @Test
    void error_mapping_covers_each_veto_type() {
        var prop = facade.managedObject().objSpec().getProperty("label").orElseThrow();
        assertInstanceOf(InteractionError.Hidden.class,
                InteractionError.from(prop, new InteractionOutcome.Denied(
                        InteractionVeto.hidden(new Consent.Veto("hidden")))),
                "a HIDDEN veto maps to a Hidden error");
        assertInstanceOf(InteractionError.Disabled.class,
                InteractionError.from(prop, new InteractionOutcome.Denied(
                        InteractionVeto.readonly(new Consent.Veto("readonly")))),
                "a READONLY veto maps to a Disabled error");
        assertInstanceOf(InteractionError.Invalid.class,
                InteractionError.from(prop, new InteractionOutcome.Denied(
                        InteractionVeto.invalid(new Consent.Veto("invalid")))),
                "an INVALID veto maps to an Invalid error");
    }

}