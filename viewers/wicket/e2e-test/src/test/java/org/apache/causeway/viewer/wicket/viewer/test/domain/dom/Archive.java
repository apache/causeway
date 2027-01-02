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

import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import org.apache.causeway.applib.annotation.Action;
import org.apache.causeway.applib.annotation.Bounding;
import org.apache.causeway.applib.annotation.DomainObject;
import org.apache.causeway.applib.annotation.Editing;
import org.apache.causeway.applib.annotation.Nature;
import org.apache.causeway.applib.annotation.ObjectSupport;
import org.apache.causeway.applib.annotation.Property;
import org.apache.causeway.applib.annotation.PropertyLayout;
import org.apache.causeway.applib.annotation.SemanticsOf;
import org.apache.causeway.applib.annotation.Where;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A domain object used to pin the Wicket viewer behaviour around object resolution,
 * member consent and action invocation (CAUSEWAY-4086 phase 5).
 *
 * <p>
 *     The {@link #hidden()} method installs a {@code HiddenObjectFacet} on this
 *     type, to exercise object-level visibility (CAUSEWAY-4050).  The Wicket
 *     viewer does not yet enforce object-level visibility on its resolution path
 *     (analysis finding S1); the scenario tests pin the current behaviour, and
 *     the security addition - like the one for the RO viewer in phase 4 - will
 *     flip the pinned expectations after sign-off.
 * </p>
 */
@Entity
@Table(
        schema = "public",
        name = "Archive"
)
@jakarta.inject.Named("wicket.e2e.Archive")
@NoArgsConstructor
@DomainObject(nature = Nature.ENTITY, bounding = Bounding.BOUNDED)
public class Archive {

    public Archive(final String label, final String content, final boolean confidential) {
        this.label = label;
        this.content = content;
        this.confidential = confidential;
    }

    @Id
    @GeneratedValue
    @Getter
    private Long id;

    @Getter @Setter
    @Property(editing = Editing.ENABLED)
    private String label;

    @Getter @Setter
    private String content;

    @Getter
    private boolean confidential;

    @OneToMany(mappedBy = "archive", cascade = CascadeType.ALL, orphanRemoval = true)
    @Getter
    private final Set<ArchiveEntry> entries = new LinkedHashSet<>();

    @ObjectSupport
    public String title() {
        return label;
    }

    /**
     * Object-level hiding (CAUSEWAY-4050): when {@code true}, the entire instance is hidden.
     */
    public boolean hidden() {
        return confidential;
    }

    /**
     * A regular property, hidden imperatively via {@code hideSecretNote()}.
     * Used to verify that the viewer honours member-level visibility consent.
     */
    @Property
    public String getSecretNote() {
        return "CONFIDENTIAL_MEMBER_VALUE";
    }

    public boolean hideSecretNote() {
        return true;
    }

    /**
     * A regular property, hidden via {@code @PropertyLayout(hidden = Where.EVERYWHERE)}.
     */
    @Property
    @PropertyLayout(hidden = Where.EVERYWHERE)
    public String getInternalCode() {
        return "INTERNAL_CODE_VALUE";
    }

    @Action(semantics = SemanticsOf.IDEMPOTENT)
    public Archive rename(final String newLabel) {
        this.label = newLabel;
        return this;
    }

    @Action(semantics = SemanticsOf.IDEMPOTENT)
    public Archive merge(final Archive other) {
        this.label = this.label + " + " + other.getLabel();
        return this;
    }

    /**
     * An action without parameters, so that it can be invoked directly
     * (no prompt dialog), to pin the action invocation path.
     */
    @Action(semantics = SemanticsOf.IDEMPOTENT)
    public Archive seal() {
        this.content = this.content + " [SEALED]";
        return this;
    }

}
