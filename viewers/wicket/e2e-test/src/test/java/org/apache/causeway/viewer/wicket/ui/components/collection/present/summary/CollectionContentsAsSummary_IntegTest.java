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
package org.apache.causeway.viewer.wicket.ui.components.collection.present.summary;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

import org.junit.jupiter.api.Test;

import org.apache.causeway.applib.annotation.Where;
import org.apache.causeway.core.hull.InteractionOutcome;
import org.apache.causeway.core.hull.MemberAccess;
import org.apache.causeway.core.hull.MemberAccessContext;
import org.apache.causeway.core.metamodel.consent.InteractionInitiatedBy;
import org.apache.causeway.core.metamodel.interactions.managed.MemberInteraction;
import org.apache.causeway.core.metamodel.interactions.managed.ManagedCollection;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.spec.ObjectSpecification;
import org.apache.causeway.core.metamodel.tabular.DataRow;
import org.apache.causeway.core.metamodel.spec.feature.MixedIn;
import org.apache.causeway.viewer.wicket.viewer.test.Abstract_IntegTest;
import org.apache.causeway.viewer.wicket.viewer.test.domain.dom.ArchiveEntry;

/**
 * Pins the member-level security fix (CAUSEWAY-4086) in the Wicket collection
 * summary: {@link CollectionContentsAsSummary.Summary} must aggregate only the
 * values the user is allowed to see.  A member hidden in the table context -
 * the context the summary renders in, and the same context the data table uses
 * for its cell visibility - is read as {@link InteractionOutcome#Denied} and
 * contributes nothing to sum / avg / min / max.
 *
 * <p>
 *     This test lives in the summary panel own package, because the panel is
 *     package-private (it is minted by {@link CollectionContentsAsSummaryFactory}
 *     only).  It pins the aggregation itself; the element-level question -
 *     whether hidden collection objects are excluded from the rows the summary
 *     aggregates over - is a separate, deferred concern.
 * </p>
 */
class CollectionContentsAsSummary_IntegTest extends Abstract_IntegTest {

    /**
     * The context the summary renders in: the same {@code Where.ALL_TABLES}
     * that the data table uses for cell visibility.
     */
    private static final MemberAccessContext IN_TABLE_CONTEXT = new MemberAccessContext(
            InteractionInitiatedBy.USER, Where.ALL_TABLES, MemberInteraction.AccessIntent.ACCESS);

    @Test
    void summary_view_is_offered_for_element_type_with_big_decimal() {
        run(() -> {
            var archive = archiveRepository.createWithEntries(
                    "Public Archive", "Visible content", false,
                    List.of(new ArchiveEntry(BigDecimal.TEN, new BigDecimal("1000"))));
            var mo = metaModelContext.getObjectManager().adapt(archive);
            var entriesAssoc = mo.objSpec().getCollection("entries").orElseThrow();
            assertTrue(entriesAssoc.getElementType().streamAssociations(MixedIn.EXCLUDED)
                    .anyMatch(CollectionContentsAsSummaryFactory.OF_TYPE_BIGDECIMAL),
                    "the summary presentation is offered for an element type with a BigDecimal member");
        });
    }

    @Test
    void summary_aggregates_the_visible_member() {
        run(() -> {
            var entryMoes = givenEntriesWithAmounts();
            var amountProp = entrySpecOf(entryMoes).getProperty("amount").orElseThrow();
            var summary = new CollectionContentsAsSummary.Summary(entryMoes, amountProp);
            assertEquals(new BigDecimal("30"), summary.getTotal());
            assertEquals(new BigDecimal("15.00"), summary.getAverage());
            assertEquals(new BigDecimal("10"), summary.getMin());
            assertEquals(new BigDecimal("20"), summary.getMax());
            assertFalse(summary.isHiddenOnEveryElement(),
                    "a visible member is rendered as a summary row");
        });
    }

    @Test
    void summary_excludes_the_member_hidden_in_table_context() {
        run(() -> {
            var entryMoes = givenEntriesWithAmounts();
            var secretProp = entrySpecOf(entryMoes).getProperty("secretAmount").orElseThrow();
            // the member is hidden in the table context: the summary sees it as Denied
            var probe = new MemberAccess(entryMoes.get(0), secretProp, IN_TABLE_CONTEXT);
            assertInstanceOf(InteractionOutcome.Denied.class, probe.read());
            var summary = new CollectionContentsAsSummary.Summary(entryMoes, secretProp);
            assertEquals(BigDecimal.ZERO, summary.getTotal(), "the hidden member contributes nothing to the sum");
            assertNull(summary.getAverage(), "the hidden member contributes nothing to the average");
            assertNull(summary.getMin(), "the hidden member contributes nothing to the min");
            assertNull(summary.getMax(), "the hidden member contributes nothing to the max");
            assertTrue(summary.getValues().stream().allMatch(Objects::isNull),
                    "the hidden member discloses no per-element values");
            assertTrue(summary.isHiddenOnEveryElement(),
                    "a member denied on every element is not rendered at all");
        });
    }

    @Test
    void summary_over_table_rows_excludes_hidden_elements() {
        run(() -> {
            var archive = archiveRepository.createWithEntries(
                    "Public Archive", "Visible content", false,
                    List.of(
                            new ArchiveEntry(BigDecimal.TEN, new BigDecimal("1000"), false),
                            new ArchiveEntry(new BigDecimal("20"), new BigDecimal("2000"), false),
                            new ArchiveEntry(new BigDecimal("1000"), new BigDecimal("9999"), true)));
            var mo = metaModelContext.getObjectManager().adapt(archive);
            var managedCollection = ManagedCollection
                    .lookupCollection(mo, "entries", Where.OBJECT_FORMS)
                    .orElseThrow();
            var rowElements = managedCollection.createDataTableModel()
                    .dataRowsFilteredAndSortedObservable()
                    .getValue()
                    .map(DataRow::rowElement)
                    .toList();
            assertEquals(2, rowElements.size(), "the data table excludes the hidden entry");
            var amountProp = entrySpecOf(rowElements).getProperty("amount").orElseThrow();
            var summary = new CollectionContentsAsSummary.Summary(rowElements, amountProp);
            assertEquals(new BigDecimal("30"), summary.getTotal(),
                    "the hidden entry amount is not folded into the aggregate");
        });
    }

    private List<ManagedObject> givenEntriesWithAmounts() {
        var archive = archiveRepository.createWithEntries(
                "Public Archive", "Visible content", false,
                List.of(
                        new ArchiveEntry(BigDecimal.TEN, new BigDecimal("1000")),
                        new ArchiveEntry(new BigDecimal("20"), new BigDecimal("2000"))));
        var mo = metaModelContext.getObjectManager().adapt(archive);
        var entriesAssoc = mo.objSpec().getCollection("entries").orElseThrow();
        var outcome = new MemberAccess(mo, entriesAssoc, MemberAccessContext.forUser()).read();
        var multiple = assertInstanceOf(InteractionOutcome.Multiple.class, outcome);
        assertEquals(2, multiple.elements().size(), "the fixture entries must be readable via the hull");
        return multiple.elements().stream().toList();
    }

    private static ObjectSpecification entrySpecOf(final List<ManagedObject> entryMoes) {
        return entryMoes.get(0).objSpec();
    }

}