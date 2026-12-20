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
package org.apache.causeway.viewer.graphql.viewer.test.e2e.special;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

import jakarta.inject.Inject;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;

import org.apache.causeway.applib.services.bookmark.Bookmark;

import org.apache.causeway.viewer.graphql.viewer.test.domain.dept.Archive;
import org.apache.causeway.viewer.graphql.viewer.test.domain.dept.ArchiveRepository;
import org.apache.causeway.viewer.graphql.viewer.test.e2e.Abstract_IntegTest;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies object-level visibility enforcement (CAUSEWAY-4050, CWE-863).
 * <p>
 * Member-level visibility was hardened previously; these tests cover the orthogonal
 * concern of the <i>owner object</i> itself being hidden (eg via a {@code hidden()}
 * method, a removed/transient entity, or an object-level authorizator). Previously the
 * GraphQL engine resolved domain objects by {@code id}/{@code ref} without checking
 * object-level visibility, so a hidden object's data could be read, mutated, passed as
 * an action parameter, and probed via {@code _meta}.
 * <p>
 * A hidden object is now indistinguishable from a nonexisting one: reads resolve to
 * {@code null}, and mutations/parameters are rejected, without disclosing existence.
 */
//NOT USING @Transactional since we are running server within same transaction otherwise
@Order(63)
@ActiveProfiles("test")
public class ObjectVisibility_IntegTest extends Abstract_IntegTest {

    private static final String HIDDEN_LABEL = "Confidential Archive";
    private static final String HIDDEN_CONTENT = "TOP_SECRET_CONTENT";
    private static final String VISIBLE_LABEL = "Public Archive";
    private static final String VISIBLE_CONTENT = "PUBLIC_CONTENT";
    private static final String TAMPERED = "TAMPERED_VALUE";

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Inject protected ArchiveRepository archiveRepository;

    private String hiddenArchiveId;
    private String visibleArchiveId;
    private Bookmark hiddenArchiveBookmark;
    private Bookmark visibleArchiveBookmark;

    @Override
    @BeforeEach
    protected void beforeEach() {
        super.beforeEach();
        transactionService.runTransactional(Propagation.REQUIRED, () -> {
            Archive hidden = archiveRepository.create(HIDDEN_LABEL, HIDDEN_CONTENT, true);
            Archive visible = archiveRepository.create(VISIBLE_LABEL, VISIBLE_CONTENT, false);
            hiddenArchiveBookmark = bookmarkService.bookmarkFor(hidden).orElseThrow();
            visibleArchiveBookmark = bookmarkService.bookmarkFor(visible).orElseThrow();
            hiddenArchiveId = hiddenArchiveBookmark.identifier();
            visibleArchiveId = visibleArchiveBookmark.identifier();
        });
    }

    @Override
    @AfterEach
    protected void afterEach() {
        transactionService.runTransactional(Propagation.REQUIRED, () -> {
            archiveRepository.removeAll();
        });
        super.afterEach();
    }

    /**
     * A hidden object must not be readable: the query resolves to {@code null},
     * exactly as a nonexisting object would, so existence is not disclosed.
     */
    @Test
    void hiddenObjectIsNotReadable() throws Exception {
        var response = executeGraphQl("""
                query($id: ID!) {
                  rich {
                    university_dept_Archive(object: {id: $id}) {
                      label { get }
                      content { get }
                    }
                  }
                }
                """, Map.of("id", hiddenArchiveId));

        assertThat(response.at("/errors").isMissingNode()).isTrue();
        assertThat(response.at("/data/rich/university_dept_Archive").isNull()).isTrue();
        assertThat(response.toString())
                .doesNotContain(HIDDEN_CONTENT)
                .doesNotContain(HIDDEN_LABEL);
    }

    /**
     * Parity guard: a visible object remains fully readable (the fix must not over-block).
     */
    @Test
    void visibleObjectIsReadable() throws Exception {
        var response = executeGraphQl("""
                query($id: ID!) {
                  rich {
                    university_dept_Archive(object: {id: $id}) {
                      label { get }
                      content { get }
                    }
                  }
                }
                """, Map.of("id", visibleArchiveId));

        assertThat(response.at("/errors").isMissingNode()).isTrue();
        var archive = response.at("/data/rich/university_dept_Archive");
        assertThat(archive.at("/label/get").stringValue()).isEqualTo(VISIBLE_LABEL);
        assertThat(archive.at("/content/get").stringValue()).isEqualTo(VISIBLE_CONTENT);
    }

    /**
     * A property mutation targeting a hidden object must be rejected, leaving state unchanged.
     */
    @Test
    void hiddenObjectPropertyMutationIsRejected() throws Exception {
        var response = executeGraphQl("""
                mutation($id: ID!, $label: String!) {
                  university_dept_Archive__label(_target: {id: $id}, label: $label) {
                    label { get }
                  }
                }
                """, Map.of("id", hiddenArchiveId, "label", TAMPERED));

        assertThat(response.at("/errors").isMissingNode()).isFalse();
        assertThat(response.at("/data/university_dept_Archive__label").isNull()).isTrue();
        assertThat(loadArchive(hiddenArchiveBookmark).getLabel()).isEqualTo(HIDDEN_LABEL);
    }

    /**
     * An action mutation targeting a hidden object must be rejected, leaving state unchanged.
     */
    @Test
    void hiddenObjectActionMutationIsRejected() throws Exception {
        var response = executeGraphQl("""
                mutation($id: ID!, $newLabel: String!) {
                  university_dept_Archive__rename(_target: {id: $id}, newLabel: $newLabel) {
                    label { get }
                  }
                }
                """, Map.of("id", hiddenArchiveId, "newLabel", TAMPERED));

        assertThat(response.at("/errors").isMissingNode()).isFalse();
        assertThat(response.at("/data/university_dept_Archive__rename").isNull()).isTrue();
        assertThat(loadArchive(hiddenArchiveBookmark).getLabel()).isEqualTo(HIDDEN_LABEL);
    }

    /**
     * A hidden object passed as an action parameter must be rejected: the action is not
     * executed against the visible target, and the hidden object's content is not disclosed.
     */
    @Test
    void hiddenObjectAsActionParameterIsRejected() throws Exception {
        var response = executeGraphQl("""
                mutation($targetId: ID!, $otherId: ID!) {
                  university_dept_Archive__merge(_target: {id: $targetId}, other: {id: $otherId}) {
                    label { get }
                  }
                }
                """, Map.of("targetId", visibleArchiveId, "otherId", hiddenArchiveId));

        assertThat(response.at("/errors").isMissingNode()).isFalse();
        // the merge was not executed, so the visible target is unchanged
        assertThat(loadArchive(visibleArchiveBookmark).getLabel()).isEqualTo(VISIBLE_LABEL);
        assertThat(response.toString()).doesNotContain(HIDDEN_CONTENT);
    }

    /**
     * Parity guard: a mutation on a visible object succeeds (the enforcement must not over-block).
     */
    @Test
    void visibleObjectMutationSucceeds() throws Exception {
        var response = executeGraphQl("""
                mutation($id: ID!, $newLabel: String!) {
                  university_dept_Archive__rename(_target: {id: $id}, newLabel: $newLabel) {
                    label { get }
                  }
                }
                """, Map.of("id", visibleArchiveId, "newLabel", "Renamed Archive"));

        assertThat(response.at("/errors").isMissingNode()).isTrue();
        assertThat(response.at("/data/university_dept_Archive__rename/label/get").stringValue())
                .isEqualTo("Renamed Archive");
        assertThat(loadArchive(visibleArchiveBookmark).getLabel()).isEqualTo("Renamed Archive");
    }

    // -- HELPERS

    private Archive loadArchive(final Bookmark bookmark) {
        return transactionService.callTransactional(
                Propagation.REQUIRED,
                () -> (Archive) bookmarkService.lookup(bookmark).orElseThrow())
                .valueAsNonNullElseFail();
    }

    private JsonNode executeGraphQl(
            final String query,
            final Map<String, ?> variables) throws Exception {
        var requestBody = objectMapper.writeValueAsString(Map.of(
                "query", query,
                "variables", variables));
        var request = HttpRequest.newBuilder()
                .uri(URI.create(String.format("http://0.0.0.0:%d/graphql", port)))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();
        var response = HttpClient.newHttpClient().send(
                request,
                HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        return objectMapper.readTree(response.body());
    }
}