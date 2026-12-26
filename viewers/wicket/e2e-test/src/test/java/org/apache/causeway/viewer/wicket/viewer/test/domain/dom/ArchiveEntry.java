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
package org.apache.causeway.viewer.wicket.viewer.test.domain.dom;

import java.math.BigDecimal;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import org.apache.causeway.applib.annotation.DomainObject;
import org.apache.causeway.applib.annotation.Nature;
import org.apache.causeway.applib.annotation.ObjectSupport;
import org.apache.causeway.applib.annotation.Property;
import org.apache.causeway.applib.annotation.PropertyLayout;
import org.apache.causeway.applib.annotation.Where;

import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * A child entry of an {@link Archive}.  Exists solely to give the {@link Archive}
 * fixture a collection member, which the hull scenario test uses to pin the
 * {@code InteractionOutcome.Multiple} (collection) case (CAUSEWAY-4086 phase 6).
 *
 * <p>
 *     The {@code amount} / {@code secretAmount} members pin the Wicket collection
 *     summary security fix (CAUSEWAY-4086): the summary aggregates only the
 *     values the user may see, and {@code secretAmount} - hidden in the table
 *     context - must not leak into the aggregates.  The {@code hidden()} method
 *     (object-level hiding, CAUSEWAY-4050) pins the data-table row filter: a
 *     hidden entry is excluded from the table rows, and from anything aggregating
 *     over them.
 * </p>
 */
@Entity
@Table(
        schema = "public",
        name = "ArchiveEntry"
)
@jakarta.inject.Named("wicket.e2e.ArchiveEntry")
@NoArgsConstructor
@DomainObject(nature = Nature.ENTITY)
public class ArchiveEntry {

    @Id
    @GeneratedValue
    @Getter
    private Long id;

    @ManyToOne
    private Archive archive;

    /**
     * A visible amount; the collection summary aggregates over it.
     */
    @Getter
    @Property
    private BigDecimal amount;

    /**
     * Hidden in the table context ({@link Where#ALL_TABLES}) - the same context
     * the data table uses for cell visibility; the collection summary must not
     * fold it into its aggregates.
     */
    @Getter
    @Property
    @PropertyLayout(hidden = Where.ALL_TABLES)
    private BigDecimal secretAmount;

    /**
     * Object-level hiding (CAUSEWAY-4086): when {@code true}, the entire entry
     * is hidden; the data table must exclude it from its rows.
     */
    private boolean hiddenEntry;

    public ArchiveEntry(final BigDecimal amount, final BigDecimal secretAmount) {
        this(amount, secretAmount, false);
    }

    public ArchiveEntry(final BigDecimal amount, final BigDecimal secretAmount, final boolean hiddenEntry) {
        this.amount = amount;
        this.secretAmount = secretAmount;
        this.hiddenEntry = hiddenEntry;
    }

    /**
     * Package-private, so that it is not discovered as an action.
     */
    void assignArchive(final Archive archive) {
        this.archive = archive;
    }

    @ObjectSupport
    public String title() {
        return "Entry " + amount;
    }

    /**
     * Object-level hiding (CAUSEWAY-4086): when {@code true}, the entry is hidden
     * (CAUSEWAY-4050 convention), and the data table excludes it from its rows.
     */
    public boolean hidden() {
        return hiddenEntry;
    }
}
