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
package org.apache.causeway.viewer.restfulobjects.test.scenarios.archive;

import static org.assertj.core.api.Assertions.assertThat;

import org.apache.causeway.applib.services.bookmark.Bookmark;
import org.apache.causeway.viewer.restfulobjects.test.domain.dom.Archive;
import org.apache.causeway.viewer.restfulobjects.test.domain.dom.ArchiveRepository;
import org.apache.causeway.viewer.restfulobjects.test.scenarios.Abstract_IntegTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Propagation;

import jakarta.inject.Inject;

import lombok.extern.slf4j.Slf4j;

/**
 * Scenario tests pinning the RO viewer's behavior with respect to object-level visibility
 * (CAUSEWAY-4050; CAUSEWAY-4086 phase 4).
 *
 * <p>
 *     The {@link Archive} fixture declares a {@code hidden()} method, which installs a
 *     {@code HiddenObjectFacet} on the type. The GraphQL viewer enforces object-level
 *     visibility (via {@code ObjectResolution.isObjectVisible} / {@code MmVisibilityUtils.isVisible});
 *     enforcement in the RO viewer is deferred pending sign-off, so the RO read path
 *     (which currently resolves via bookmark and loads the object without any
 *     object-level visibility check) still serves hidden instances with 200 OK: the object
 *     shell (links, extensions.oid, domainType, instanceId) is rendered, but no members are
 *     rendered at all (empty {@code members} map, fallback title). The tests below pin that
 *     current behavior, so that flipping to enforcement (404 NOT_FOUND) is a deliberate,
 *     visible change.
 * </p>
 */
@Slf4j
class ObjectVisibility_IntegTest extends Abstract_IntegTest {

    @Inject
    private ArchiveRepository archiveRepository;

    @Override
    @AfterEach
    protected void afterEach() {
        transactionService.runTransactional(Propagation.REQUIRES_NEW, () -> {
            archiveRepository.removeAll();
        });
        super.afterEach();
    }

    @Test
    void visible_archive_is_rendered() {

        // given
        Bookmark bookmark = transactionService.callTransactional(Propagation.REQUIRED, () -> {
            Archive archive = archiveRepository.create("Public Archive", "Visible content", false);
            return bookmarkService.bookmarkFor(archive).orElseThrow();
        }).valueAsNonNullElseFail();

        // when
        var response = restGetJson("/objects/%s/%s".formatted(bookmark.logicalTypeName(), bookmark.identifier()), log);

        // then
        var entity = response.body(String.class);
        assertThat(entity)
            .containsPattern("\"domainType\"\\s*:\\s*\"university.dept.Archive\"")
            .containsPattern("\"instanceId\"\\s*:\\s*\"%s\"".formatted(bookmark.identifier()))
            .contains("Public Archive");
    }

    @Test
    void hidden_archive_is_still_rendered__pinning_current_behavior() {

        // given - an archive whose hidden() returns true (CAUSEWAY-4050 object-level hiding)
        Bookmark bookmark = transactionService.callTransactional(Propagation.REQUIRED, () -> {
            Archive archive = archiveRepository.create("Confidential Archive", "Confidential content", true);
            return bookmarkService.bookmarkFor(archive).orElseThrow();
        }).valueAsNonNullElseFail();

        // when
        var response = restGetJson("/objects/%s/%s".formatted(bookmark.logicalTypeName(), bookmark.identifier()), log);

        // then
        // PIN: object-level visibility enforcement in the RO viewer is deferred pending sign-off
        // (CAUSEWAY-4086 phase 4), so a hidden instance currently still renders with 200 OK:
        // the object shell (links, oid, domainType, instanceId) is served, but no members are
        // rendered at all (empty "members" map, fallback title).
        // When enforcement is implemented, this test must flip to expect 404 NOT_FOUND.
        var entity = response.body(String.class);
        assertThat(entity)
            .containsPattern("\"domainType\"\\s*:\\s*\"university.dept.Archive\"")
            .containsPattern("\"instanceId\"\\s*:\\s*\"%s\"".formatted(bookmark.identifier()))
            .containsPattern("\"members\"\\s*:\\s*\\{\\s*\\}");
    }

}