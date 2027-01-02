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

import org.apache.causeway.commons.collections.Can;
import org.apache.causeway.core.metamodel.interactions.managed.InteractionVeto;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.ObjectSpecification;

/**
 * The result of a checked interaction with the hull: an action invocation, or a
 * member {@code read()} / {@code write()}.
 *
 * <h2>Why</h2>
 *
 * A checked interaction either succeeds or is vetoed; collapsing a veto into an
 * empty result (eg an {@link java.util.Optional}) loses the governing
 * {@link InteractionVeto}, which a client needs in order to report or branch on
 * the denial.  {@code InteractionOutcome} makes both the success and the denial
 * first-class, and - unlike a thrown exception - a denial is a returned value,
 * so the caller decides how, or whether, to surface it.
 *
 * <h2>Cardinality</h2>
 *
 * The three granted cases reflect the cardinality of the result:
 * <ul>
 *     <li>{@link Empty} - no value: a visible member that holds nothing;</li>
 *     <li>{@link Single} - one value;</li>
 *     <li>{@link Multiple} - many values: the contents of a collection member.</li>
 * </ul>
 *
 * @see MemberAccess
 */
public sealed interface InteractionOutcome {

    /**
     * Granted, but with no value: the member is visible yet holds nothing (a
     * singular member with no value).  Carries the {@link ObjectSpecification}
     * of the expected value type, so that a caller still knows what type was
     * expected.
     */
    record Empty(ObjectSpecification objSpec) implements InteractionOutcome {
    }

    /**
     * Granted, with a single value.
     */
    record Single(ManagedObject element) implements InteractionOutcome {
    }

    /**
     * Granted, with many values: the contents of a collection member, possibly
     * empty - and, for a USER-initiated read, excluding elements the user may
     * not see (hidden, removed or transient objects), mirroring the data-table
     * row filter (CAUSEWAY-4086).
     */
    record Multiple(Can<ManagedObject> elements) implements InteractionOutcome {
    }

    /**
     * Denied: the interaction was vetoed.  Carries the governing
     * {@link InteractionVeto}, whose {@link InteractionVeto.VetoType} says
     * whether the member was hidden, read-only, or invalid.
     */
    record Denied(InteractionVeto veto) implements InteractionOutcome {
    }
}
