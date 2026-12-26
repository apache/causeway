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
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import org.apache.causeway.applib.annotation.Where;
import org.apache.causeway.applib.services.bookmark.Bookmark;
import org.apache.causeway.core.metamodel.interactions.managed.ManagedAction;
import org.apache.causeway.core.metamodel.interactions.managed.ManagedCollection;
import org.apache.causeway.core.metamodel.tabular.DataTableInteractive;
import org.apache.causeway.viewer.wicket.model.util.PageParameterUtils;
import org.apache.causeway.viewer.wicket.viewer.test.Abstract_IntegTest;
import org.apache.causeway.viewer.wicket.viewer.test.domain.dom.Archive;
import org.apache.causeway.viewer.wicket.viewer.test.domain.dom.ArchiveEntry;

/**
 * Pins the element-level security fix (CAUSEWAY-4086): objects this user may not
 * see (hidden via the {@code hidden()} convention - object-level visibility,
 * CAUSEWAY-4050) are excluded from data-table rows, so that they are neither
 * rendered nor folded into aggregates over the rows (eg the Wicket collection
 * summary, which aggregates the table rows - see
 * {@code CollectionContentsAsSummary_IntegTest#summary_over_table_rows_excludes_hidden_elements}).
 *
 * <p>
 *     The filter lives in {@code DataTableInternal} - the single aggregation
 *     point for table rows - and uses the metamodel element-visibility filter
 *     ({@code MmVisibilityUtils.filterOn}), the same one applied to choices and
 *     autocomplete.  It restores the intent of ISIS-985, which CAUSEWAY-2297
 *     dropped ("redundant, has major performance impact") and CAUSEWAY-3772
 *     dead-coded; unlike the original per-page filter, it runs once per table
 *     construction.
 * </p>
 *
 * <p>
 *     Also pins the null action-result contract of {@code DataTableInteractive.forAction}
 *     (CAUSEWAY-4086 bug fix: a missing {@code return} made a null result throw
 *     {@code unexpectedCodeReach} rather than yield an empty table).
 * </p>
 */
class DataTableVisibility_IntegTest extends Abstract_IntegTest {

    @Test
    void hidden_entry_is_excluded_from_data_table_elements_and_rows() {
        run(() -> {
            var archive = givenArchiveWithOneHiddenEntry();
            var mo = metaModelContext.getObjectManager().adapt(archive);
            var managedCollection = ManagedCollection
                    .lookupCollection(mo, "entries", Where.OBJECT_FORMS)
                    .orElseThrow();
            var dataTable = managedCollection.createDataTableModel();

            var elements = dataTable.dataElementsObservable().getValue();
            assertEquals(2, elements.size(), "the hidden entry is excluded from the data elements");

            var amounts = elements.stream()
                    .map(element -> ((ArchiveEntry) element.getPojo()).getAmount())
                    .collect(Collectors.toSet());
            assertEquals(Set.of(new BigDecimal("10"), new BigDecimal("20")), amounts);

            var rows = dataTable.dataRowsFilteredAndSortedObservable().getValue();
            assertEquals(2, rows.size(), "the hidden entry is excluded from the rows");
        });
    }

    @Test
    void hidden_entry_is_not_rendered_on_the_object_page() {

        // given - an archive with two visible entries and one hidden entry
        Bookmark bookmark = call(() -> {
            var archive = givenArchiveWithOneHiddenEntry();
            return bookmarkService.bookmarkFor(archive).orElseThrow();
        });

        // when / then - the visible entries are rendered; the hidden entry is not
        // (note: "Entry 10" is a substring of "Entry 1000", so the discriminating
        // assertions are the presence of "Entry 20" and the absence of "Entry 1000")
        run(() -> {
            wktTester.startDomainObjectPage(PageParameterUtils.createPageParametersForBookmark(bookmark));
            wktTester.assertHtmlContains("Entry 20");
            wktTester.assertHtmlNotContains("Entry 1000");
        });
    }

    @Test
    void action_with_null_result_yields_an_empty_table() {
        run(() -> {
            var archive = archiveRepository.create("Public Archive", "Visible content", false);
            var mo = metaModelContext.getObjectManager().adapt(archive);
            var managedAction = ManagedAction
                    .lookupAction(mo, "seal", Where.OBJECT_FORMS)
                    .orElseThrow();
            // BUG FIX (CAUSEWAY-4086): a null action result used to fall through the
            // missing return and throw unexpectedCodeReach; it now yields an empty table
            var table = DataTableInteractive.forAction(managedAction, null);
            assertNotNull(table);
            assertEquals(0, table.dataElementsObservable().getValue().size(),
                    "a null action result yields an empty table");
        });
    }

    private Archive givenArchiveWithOneHiddenEntry() {
        return archiveRepository.createWithEntries(
                "Public Archive", "Visible content", false,
                List.of(
                        new ArchiveEntry(BigDecimal.TEN, new BigDecimal("1000"), false),
                        new ArchiveEntry(new BigDecimal("20"), new BigDecimal("2000"), false),
                        new ArchiveEntry(new BigDecimal("1000"), new BigDecimal("9999"), true)));
    }

}