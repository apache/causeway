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
package org.apache.causeway.viewer.wicket.ui.components.attributes.blobclob;

import java.nio.charset.StandardCharsets;

import org.apache.wicket.MarkupContainer;
import org.apache.wicket.markup.IMarkupResourceStreamProvider;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.protocol.http.mock.MockHttpServletResponse;
import org.apache.wicket.request.resource.IResource;
import org.apache.wicket.util.resource.IResourceStream;
import org.apache.wicket.util.resource.StringResourceStream;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.causeway.applib.value.Blob;
import org.apache.causeway.applib.value.Clob;
import org.apache.causeway.viewer.wicket.ui.util.Wkt;

/**
 * Clicking a blob/clob download link must return a response the browser does not cache.
 * <p>
 * Download URLs are page-instance URLs ({@code wicket/page?<pageId>--<path>-download}),
 * and page ids are reused across a browser's sessions, so a cached response could otherwise
 * be served for a different object's download in a later session.
 */
class BlobOrClobDownloadCachingTest {

    private WicketTester tester;

    @BeforeEach
    void setUp() {
        tester = new WicketTester();
    }

    @AfterEach
    void tearDown() {
        tester.destroy();
    }

    @Test
    void blobDownloadIsNotCacheable() {
        final byte[] bytes = "%PDF-1.4 fake".getBytes(StandardCharsets.US_ASCII);
        final var resource = BlobAttributePanel.downloadResourceFor(
                new Blob("invoice.pdf", "application/pdf", bytes));

        final MockHttpServletResponse response = clickDownload(resource);

        assertNotCacheable(response);
        assertEquals("application/pdf", response.getContentType());
        assertAttachmentNamed(response, "invoice.pdf");
        assertArrayEquals(bytes, response.getBinaryContent());
    }

    @Test
    void clobDownloadIsNotCacheable() {
        final var resource = ClobAttributePanel.downloadResourceFor(
                new Clob("notes.txt", "text/plain", "hello"));

        final MockHttpServletResponse response = clickDownload(resource);

        assertNotCacheable(response);
        assertAttachmentNamed(response, "notes.txt");
        assertEquals("text/plain", response.getContentType());
        assertArrayEquals("hello".getBytes(StandardCharsets.UTF_8), response.getBinaryContent());
    }

    @Test
    void inlinePdfIsNotCacheable() {
        final var resource = Wkt.byteArrayResourceNoCache(
                "application/pdf", new byte[] {1, 2, 3}, null);

        final MockHttpServletResponse response = clickDownload(resource);

        assertNotCacheable(response);
        assertEquals("application/pdf", response.getContentType());
        final var disposition = response.getHeader("Content-Disposition");
        assertTrue(disposition == null || disposition.startsWith("inline"));
    }

    // -- HELPER

    private MockHttpServletResponse clickDownload(final IResource resource) {
        tester.startPage(new DownloadPage(resource));
        tester.clickLink("download", false);
        return tester.getLastResponse();
    }

    private static void assertNotCacheable(final MockHttpServletResponse response) {
        final String cacheControl = response.getHeader("Cache-Control");
        assertTrue(cacheControl != null && cacheControl.contains("no-store"),
                "expected Cache-Control to contain no-store, but was: " + cacheControl);
        assertFalse(cacheControl.matches(".*max-age=[1-9].*"),
                "expected no positive max-age, but Cache-Control was: " + cacheControl);
    }

    private static void assertAttachmentNamed(final MockHttpServletResponse response, final String fileName) {
        final String contentDisposition = response.getHeader("Content-Disposition");
        assertTrue(contentDisposition != null
                        && contentDisposition.startsWith("attachment")
                        && contentDisposition.contains(fileName),
                "unexpected Content-Disposition: " + contentDisposition);
    }

    public static class DownloadPage extends WebPage implements IMarkupResourceStreamProvider {
        private static final long serialVersionUID = 1L;

        public DownloadPage(final IResource resource) {
            add(Wkt.downloadLinkNoCache("download", resource));
        }

        @Override
        public IResourceStream getMarkupResourceStream(final MarkupContainer container, final Class<?> containerClass) {
            return new StringResourceStream("<html><body><a wicket:id=\"download\">download</a></body></html>");
        }
    }

}
