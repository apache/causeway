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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.markup.html.list.AbstractItem;
import org.apache.wicket.markup.repeater.RepeatingView;
import org.apache.wicket.model.Model;

import org.apache.causeway.applib.annotation.Where;
import org.apache.causeway.commons.internal.collections._Lists;
import org.apache.causeway.core.hull.InteractionOutcome;
import org.apache.causeway.core.hull.MemberAccess;
import org.apache.causeway.core.hull.MemberAccessContext;
import org.apache.causeway.core.metamodel.consent.InteractionInitiatedBy;
import org.apache.causeway.core.metamodel.interactions.managed.MemberInteraction;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.core.metamodel.object.MmUnwrapUtils;
import org.apache.causeway.core.metamodel.spec.ObjectSpecification;
import org.apache.causeway.core.metamodel.spec.feature.MixedIn;
import org.apache.causeway.core.metamodel.spec.feature.ObjectAssociation;
import org.apache.causeway.core.metamodel.spec.feature.OneToOneAssociation;
import org.apache.causeway.core.metamodel.tabular.DataRow;
import org.apache.causeway.core.metamodel.tabular.DataTableInteractive;
import org.apache.causeway.viewer.wicket.model.models.coll.CollectionModel;
import org.apache.causeway.viewer.wicket.ui.components.collection.count.CollectionCountProvider;
import org.apache.causeway.viewer.wicket.ui.panels.PanelAbstract;
import org.apache.causeway.viewer.wicket.ui.util.Wkt;

import de.agilecoders.wicket.core.markup.html.bootstrap.common.NotificationPanel;

/**
 * {@link PanelAbstract Panel} that represents a {@link CollectionModel
 * collection of entity}s rendered using as a table of summary values with a
 * chart alongside.
 */
class CollectionContentsAsSummary
extends PanelAbstract<DataTableInteractive, CollectionModel>
implements CollectionCountProvider {

    private static final String ID_MAX = "max";

    private static final String ID_MIN = "min";

    private static final String ID_AVG = "avg";

    private static final String ID_SUM = "sum";

    private static final String ID_PROPERTY_NAME = "propertyName";

    private static final String ID_REPEATING_SUMMARY = "repeatingSummary";

    private static final long serialVersionUID = 1L;

    private static final String ID_FEEDBACK = "feedback";

    public CollectionContentsAsSummary(final String id, final CollectionModel model) {
        super(id, model);
        buildGui();
    }

    private void buildGui() {
        var collectionModel = getModel();
        if(collectionModel.isHidden()) return;

        final ObjectSpecification elementSpec = collectionModel.getElementType();

        final NotificationPanel feedback = new NotificationPanel(ID_FEEDBACK);
        feedback.setOutputMarkupId(true);
        addOrReplace(feedback);

        final Stream<OneToOneAssociation> numberAssociations = elementSpec
                .streamProperties(MixedIn.EXCLUDED)
                .filter(CollectionContentsAsSummaryFactory.OF_TYPE_BIGDECIMAL);

        final RepeatingView repeating = new RepeatingView(ID_REPEATING_SUMMARY);
        addOrReplace(repeating);

        numberAssociations.forEach(numberAssociation->{
            var visibleAdapters = collectionModel.getDataTableModel().dataRowsFilteredAndSortedObservable()
                    .getValue()
                    .map(DataRow::rowElement)
                    .toList();

            var propertyColumnName = numberAssociation.getCanonicalFriendlyName();
            Summary summary = new Summary(propertyColumnName, visibleAdapters, numberAssociation);
            if(summary.isHiddenOnEveryElement()) {
                // SECURITY (CAUSEWAY-4086): the member is denied on every element;
                // do not disclose even its presence in the summary.
                return;
            }

            AbstractItem item = new AbstractItem(repeating.newChildId());

            repeating.add(item);

            Wkt.labelAdd(item, ID_PROPERTY_NAME, propertyColumnName);
            addItem(item, ID_SUM, summary.getTotal());
            addItem(item, ID_AVG, summary.getAverage());
            addItem(item, ID_MIN, summary.getMin());
            addItem(item, ID_MAX, summary.getMax());
        });

    }

    public static class Summary {

        private BigDecimal sum = BigDecimal.ZERO;
        private BigDecimal min = null;
        private BigDecimal max = null;
        private final List<String> titles = new ArrayList<>();
        private final List<BigDecimal> values = new ArrayList<>();
        private final BigDecimal average;
        private final String propertyName;
        private final boolean hiddenOnEveryElement;

        public Summary(final List<ManagedObject> adapters, final ObjectAssociation numberAssociation) {
            this(null, adapters, numberAssociation);
        }

        public Summary(final String propertyName, final List<ManagedObject> mos, final ObjectAssociation numberAssociation) {
            this.propertyName = propertyName;
            final var memberAccessContext = new MemberAccessContext(
                    InteractionInitiatedBy.USER, Where.ALL_TABLES, MemberInteraction.AccessIntent.ACCESS);
            int nonNullCount = 0;
            int deniedCount = 0;
            for (var mo : mos) {
                titles.add(mo.getTitle());
                // SECURITY (CAUSEWAY-4086): checked read; a member this user cannot see is
                // Denied and skipped, rather than read and folded into the aggregate.
                final var outcome = new MemberAccess(mo, numberAssociation, memberAccessContext).read();
                if(outcome instanceof InteractionOutcome.Denied) {
                    deniedCount++;
                }
                BigDecimal value = null;
                if (outcome instanceof InteractionOutcome.Single single) {
                    final Object valueObj = MmUnwrapUtils.single(single.element());
                    if (valueObj != null) {
                        value = (BigDecimal) valueObj;
                    }
                }
                if (value == null) {
                    values.add(null);
                    continue;
                }

                nonNullCount++;
                sum = sum.add(value);
                min = min != null && min.compareTo(value) < 0 ? min : value;
                max = max != null && max.compareTo(value) > 0 ? max : value;
                values.add(value);
            }
            average = nonNullCount != 0 ? sum.divide(BigDecimal.valueOf(nonNullCount), 2, RoundingMode.HALF_UP) : null;
            this.hiddenOnEveryElement = !mos.isEmpty() && deniedCount == mos.size();
        }

        /**
         * Whether this member was denied on every element of the collection.  In that case
         * the member discloses nothing here - not even its presence in a summary row - so
         * the viewer should not render the row at all (CAUSEWAY-4086).
         */
        public boolean isHiddenOnEveryElement() {
            return hiddenOnEveryElement;
        }

        public String getPropertyName() {
            return propertyName;
        }
        public BigDecimal getTotal() {
            return sum;
        }
        public BigDecimal getAverage() {
            return average;
        }
        public BigDecimal getMax() {
            return max;
        }
        public BigDecimal getMin() {
            return min;
        }
        public List<String> getTitles() {
            return Collections.unmodifiableList(titles);
        }
        public List<BigDecimal> getValues() {
            return Collections.unmodifiableList(values);
        }
        public List<Number> getValuesAsNumbers() {
            return asNumbers(getValues());
        }

        private static List<Number> asNumbers(final List<BigDecimal> values) {
            return _Lists.map(values, Number.class::cast);
        }

    }

    private void addItem(final AbstractItem item, final String id, final BigDecimal amt) {
        TextField<String> textField = new TextField<>(id, new Model<>(format(amt)));
        item.add(textField);
    }

    private String format(final BigDecimal amt) {
        return amt != null ? amt.setScale(2, RoundingMode.HALF_UP).toPlainString() : "";
    }

    @Override
    protected void onModelChanged() {
        buildGui();
    }

    @Override
    public Integer getCount() {
        final CollectionModel model = getModel();
        return model.getElementCount();
    }

}
