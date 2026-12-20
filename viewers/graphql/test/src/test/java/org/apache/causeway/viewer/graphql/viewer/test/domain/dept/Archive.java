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
package org.apache.causeway.viewer.graphql.viewer.test.domain.dept;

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
 * Test domain object used to verify object-level visibility enforcement (CAUSEWAY-4050).
 * <p>
 * When {@code confidential}, the {@link #hidden()} method causes the entire instance
 * to be hidden, mirroring the way a domain object can be hidden at the object level
 * (as opposed to hiding individual members).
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