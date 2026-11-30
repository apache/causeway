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
package org.apache.causeway.viewer.wicket.viewer.integration;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import org.apache.wicket.MarkupContainer;
import org.apache.wicket.Session;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.mock.MockApplication;
import org.apache.wicket.request.Request;
import org.apache.wicket.request.Response;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Page ids are allocated by {@link AuthenticatedWebSessionForCauseway} from a time-seeded
 * {@link PageIdSequence}, so that a browser's later sessions do not reuse an earlier session's
 * page ids (and hence its page-instance URLs).
 */
class AuthenticatedWebSessionForCauseway_PageIdsTest {

    private final List<WicketTester> testers = new ArrayList<>();

    @AfterEach
    void tearDown() {
        testers.forEach(WicketTester::destroy);
    }

    @Test
    void firstPageIdIsTheSeed() {
        final WicketTester tester = testerWithSessionSeededAt(218_214_000);

        assertEquals(218_214_000, renderPage(tester));
    }

    @Test
    void pageIdsAreConsecutive() {
        final WicketTester tester = testerWithSessionSeededAt(1_000);

        assertEquals(1_000, renderPage(tester));
        assertEquals(1_001, renderPage(tester));
        assertEquals(1_002, renderPage(tester));
    }

    @Test
    void laterSessionDoesNotReuseEarlierSessionsPageIds() {
        final int t1 = 218_214_000;
        final WicketTester sessionA = testerWithSessionSeededAt(t1);
        int lastIdOfA = -1;
        for (int i = 0; i < 50; i++) {
            lastIdOfA = renderPage(sessionA);
        }

        final WicketTester sessionB = testerWithSessionSeededAt(t1 + 7_200); // 2 hours later

        assertTrue(renderPage(sessionB) > lastIdOfA);
    }

    @Test
    void pageIdCyclesBackToZeroAfterMaxValue() {
        final WicketTester tester = testerWithSessionSeededAt(Integer.MAX_VALUE);

        assertEquals(Integer.MAX_VALUE, renderPage(tester));
        assertEquals(0, renderPage(tester));
    }

    @Test
    void allocatingAPageIdMarksTheSessionDirty() throws Exception {
        final WicketTester tester = testerWithSessionSeededAt(1_000);
        final Session session = tester.getSession();
        session.bind(); // a temporary session is only marked dirty when forced
        setDirty(session, false);

        session.nextPageId();

        assertTrue(isDirty(session));
    }

    @Test
    void publicConstructorSeedsFromTheCurrentTime() {
        final int seedBefore = PageIdSequence.seedAt(java.time.Instant.now());
        final WicketTester tester = newTester(request -> new AuthenticatedWebSessionForCauseway(request));

        final int firstPageId = renderPage(tester);

        assertTrue(firstPageId >= seedBefore, "first page id " + firstPageId + " should be >= " + seedBefore);
        assertFalse(firstPageId < 100, "first page id should not start from 0");
    }

    // -- HELPER

    private WicketTester testerWithSessionSeededAt(final int seed) {
        return newTester(request -> new AuthenticatedWebSessionForCauseway(request, new PageIdSequence(seed)));
    }

    private WicketTester newTester(final java.util.function.Function<Request, Session> sessionFactory) {
        final WicketTester tester = new WicketTester(new MockApplication() {
            @Override
            public Session newSession(final Request request, final Response response) {
                return sessionFactory.apply(request);
            }
        });
        testers.add(tester);
        return tester;
    }

    private static int renderPage(final WicketTester tester) {
        tester.startPage(new SimplePage());
        return tester.getLastRenderedPage().getPageId();
    }

    // Session#dirty has no getter; read Wicket's private flag directly.
    private static Field dirtyField() throws NoSuchFieldException {
        final Field field = Session.class.getDeclaredField("dirty");
        field.setAccessible(true);
        return field;
    }

    private static boolean isDirty(final Session session) throws Exception {
        return dirtyField().getBoolean(session);
    }

    private static void setDirty(final Session session, final boolean dirty) throws Exception {
        dirtyField().setBoolean(session, dirty);
    }

    public static class SimplePage extends WebPage implements IMarkupResourceStreamProvider {
        private static final long serialVersionUID = 1L;

        @Override
        public IResourceStream getMarkupResourceStream(final MarkupContainer container, final Class<?> containerClass) {
            return new StringResourceStream("<html><body>simple</body></html>");
        }
    }

}
