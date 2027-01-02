package org.apache.causeway.core.hull;

import org.apache.causeway.core.metamodel.execution.ActionExecutor;
import org.apache.causeway.core.metamodel.execution.MemberExecutorService;
import org.apache.causeway.core.metamodel.execution.PropertyModifier;
import org.apache.causeway.core.metamodel.object.ManagedObject;

/**
 * A minimal {@link MemberExecutorService} for the hull tests.
 *
 * <p>
 *     The metamodel requires this service to be present when it constructs
 *     {@code PropertyModifyFacets} (during spec introspection), but the hull's
 *     checked read/consent operations do not invoke it - so its methods are not
 *     expected to be called by the operations pinned here.  The write-success
 *     path (which does invoke {@code setOrClearProperty}) is pinned by the
 *     Wicket e2e {@code HullMemberAccess_IntegTest}, where a persistence context
 *     is to hand.
 * </p>
 */
class MemberExecutorService_forHullTest implements MemberExecutorService {

    @Override
    public ManagedObject invokeAction(final ActionExecutor actionExecutor) {
        throw new UnsupportedOperationException("not invoked by the hull consent tests");
    }

    @Override
    public ManagedObject setOrClearProperty(final PropertyModifier propertyExecutor) {
        throw new UnsupportedOperationException("not invoked by the hull consent tests");
    }
}