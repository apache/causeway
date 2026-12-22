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
package org.apache.causeway.viewer.restfulobjects.test.domain.dom;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.apache.causeway.applib.annotation.Action;
import org.apache.causeway.applib.annotation.Bounding;
import org.apache.causeway.applib.annotation.DomainObject;
import org.apache.causeway.applib.annotation.Nature;
import org.apache.causeway.applib.annotation.SemanticsOf;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A domain object whose instances can be hidden at the object level,
 * to exercise object-level visibility (CAUSEWAY-4050, CAUSEWAY-4086 phase 4).
 *
 * <p>
 *     The {@link #hidden()} method installs a {@code HiddenObjectFacet} on this
 *     type. Enforcement of object-level visibility in the RO viewer is deferred
 *     pending sign-off, so instances that are 'hidden' currently still render;
 *     see
 *     {@code org.apache.causeway.viewer.restfulobjects.test.scenarios.archive.ObjectVisibility_IntegTest},
 *     which pins the current behavior.
 * </p>
 */
@Entity
@Table(
        schema = "public",
        name = "Archive"
)
@jakarta.inject.Named("university.dept.Archive")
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
    private String label;

    @Getter
    private String content;

    @Getter
    private boolean confidential;

    /**
     * Object-level hiding (CAUSEWAY-4050): when {@code true}, the entire instance is hidden.
     */
    public boolean hidden() {
        return confidential;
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

}