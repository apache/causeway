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

import java.util.ArrayList;
import java.util.List;

import org.apache.wicket.MarkupContainer;
import org.apache.wicket.Session;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.mock.MockApplication;
import org.apache.wicket.protocol.http.PageExpiredException;
import org.apache.wicket.request.Request;
import org.apache.wicket.request.Response;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A page-instance URL from a browser's earlier session (eg a blob download link in a tab left
 * open) must not be resolved to a page of a later session of the same browser.
 */
class AuthenticatedWebSessionForCauseway_StalePageUrlTest {

    private static boolean listenerInvoked;

    private final List<WicketTester> testers = new ArrayList<>();

    @BeforeEach
    void setUp() {
        listenerInvoked = false;
    }

    @AfterEach
    void tearDown() {
        testers.forEach(WicketTester::destroy);
    }

    @Test
    void staleUrlFromEarlierSessionIsNotResolvedInLaterSession() {
        final int t1 = 218_214_000;
        final String staleUrl = downloadUrlRenderedInSessionSeededAt(t1);

        final WicketTester laterSession = testerWithSessionSeededAt(t1 + 7_200);
        laterSession.startPage(new PageWithDownloadLink());

        replay(laterSession, staleUrl);

        assertFalse(listenerInvoked, "stale URL " + staleUrl + " reached a page of the later session");
    }

    /**
     * Characterises the defect: with page ids that restart for every session (as with Wicket's
     * default counter), the same stale URL is resolved to the later session's page.
     */
    @Test
    void withSameSeedTheStaleUrlWouldBeResolvedInLaterSession() {
        final String staleUrl = downloadUrlRenderedInSessionSeededAt(0);

        final WicketTester laterSession = testerWithSessionSeededAt(0);
        laterSession.startPage(new PageWithDownloadLink());

        replay(laterSession, staleUrl);

        assertTrue(listenerInvoked);
    }

    // -- HELPER

    private String downloadUrlRenderedInSessionSeededAt(final int seed) {
        final WicketTester earlierSession = testerWithSessionSeededAt(seed);
        final PageWithDownloadLink page = earlierSession.startPage(new PageWithDownloadLink());
        return earlierSession.urlFor((Link<?>) page.get("download")).replaceFirst("^\\./", "");
    }

    private static void replay(final WicketTester tester, final String url) {
        try {
            tester.executeUrl(url);
        } catch (PageExpiredException e) {
            // The earlier session's page has expired.
        }
    }

    private WicketTester testerWithSessionSeededAt(final int seed) {
        final WicketTester tester = new WicketTester(new MockApplication() {
            @Override
            public Session newSession(final Request request, final Response response) {
                return new AuthenticatedWebSessionForCauseway(request, new PageIdSequence(seed));
            }
        });
        testers.add(tester);
        return tester;
    }

    public static class PageWithDownloadLink extends WebPage implements IMarkupResourceStreamProvider {
        private static final long serialVersionUID = 1L;

        public PageWithDownloadLink() {
            add(new Link<Void>("download") {
                private static final long serialVersionUID = 1L;
                @Override
                public void onClick() {
                    listenerInvoked = true;
                }
            });
        }

        @Override
        public IResourceStream getMarkupResourceStream(final MarkupContainer container, final Class<?> containerClass) {
            return new StringResourceStream("<html><body><a wicket:id=\"download\">download</a></body></html>");
        }
    }

}
