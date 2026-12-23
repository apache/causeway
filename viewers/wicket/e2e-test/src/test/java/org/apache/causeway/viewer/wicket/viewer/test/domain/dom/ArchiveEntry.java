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

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import org.apache.causeway.applib.annotation.DomainObject;
import org.apache.causeway.applib.annotation.Nature;
import org.apache.causeway.applib.annotation.ObjectSupport;

import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * A child entry of an {@link Archive}.  Exists solely to give the {@link Archive}
 * fixture a collection member, which the hull scenario test uses to pin the
 * {@code InteractionOutcome.Multiple} (collection) case (CAUSEWAY-4086 phase 6).
 * No instances are created by the tests; the type exists for its element type.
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

    @ObjectSupport
    public String title() {
        return "Archive entry";
    }
}
