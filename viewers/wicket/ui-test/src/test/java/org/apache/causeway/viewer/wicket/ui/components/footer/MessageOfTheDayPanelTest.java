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
package org.apache.causeway.viewer.wicket.ui.components.footer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.causeway.applib.services.motd.MessageOfTheDay;
import org.apache.causeway.applib.services.motd.MessageOfTheDayProvider;
import org.apache.causeway.core.config.CausewayConfiguration.Viewer.Wicket.BookmarkedPages;

import org.apache.wicket.markup.Markup;
import org.apache.wicket.util.tester.WicketTester;
import org.springframework.boot.context.properties.bind.DefaultValue;

import de.agilecoders.wicket.core.Bootstrap;

class MessageOfTheDayPanelTest {

    private static final Instant DISPLAY_FROM = Instant.parse("2026-07-10T09:00:00Z");
    private static final MessageOfTheDay MESSAGE = new MessageOfTheDay(
            "<strong>Scheduled maintenance</strong>",
            "<p>Trusted <a href=\"https://status.example.com\">detail</a></p>",
            DISPLAY_FROM,
            Duration.ofHours(6));

    @Test
    void noProviderProducesNoCandidate() {
        assertTrue(MessageOfTheDayPanel.candidateFrom(Optional.empty()).isEmpty());
    }

    @Test
    void emptyProviderProducesNoCandidate() {
        final MessageOfTheDayProvider provider = Optional::empty;

        assertTrue(MessageOfTheDayPanel.candidateFrom(Optional.of(provider)).isEmpty());
    }

    @Test
    void providerCandidateReflectsChangeBetweenLookups() {
        var current = new AtomicReference<Optional<MessageOfTheDay>>(Optional.empty());
        final MessageOfTheDayProvider provider = current::get;

        assertTrue(MessageOfTheDayPanel.candidateFrom(Optional.of(provider)).isEmpty());
        current.set(Optional.of(MESSAGE));
        assertEquals(
                Optional.of(MESSAGE),
                MessageOfTheDayPanel.candidateFrom(Optional.of(provider)));
    }

    @Test
    void providerCandidateIsSelectedOnlyWhileActive() {
        final Optional<MessageOfTheDay> candidate = Optional.of(MESSAGE);

        assertTrue(MessageOfTheDayPanel.selectActive(candidate, DISPLAY_FROM.minusNanos(1)).isEmpty());
        assertTrue(MessageOfTheDayPanel.selectActive(candidate, DISPLAY_FROM).isPresent());
        assertTrue(MessageOfTheDayPanel.selectActive(candidate, DISPLAY_FROM.plus(Duration.ofHours(3))).isPresent());
        assertTrue(MessageOfTheDayPanel.selectActive(candidate, MESSAGE.displayUntil()).isEmpty());
    }

    @Test
    void subsequentSelectionReflectsExpiry() {
        final Optional<MessageOfTheDay> candidate = Optional.of(MESSAGE);

        assertTrue(MessageOfTheDayPanel.selectActive(candidate, DISPLAY_FROM).isPresent());
        assertTrue(MessageOfTheDayPanel.selectActive(candidate, MESSAGE.displayUntil()).isEmpty());
    }

    @Test
    void titleIsEscapedAndDetailHtmlIsNotEscaped() {
        final WicketTester tester = new WicketTester();
        try {
            assertTrue(MessageOfTheDayPanel.newTitleLabel("title", MESSAGE.title()).getEscapeModelStrings());
            assertFalse(MessageOfTheDayPanel.newDetailLabel("detail", MESSAGE.detailHtml()).getEscapeModelStrings());
        } finally {
            tester.destroy();
        }
    }

    @Test
    void activePanelRendersAndOpensDetailWhileExpiredPanelIsHidden() {
        final WicketTester tester = new WicketTester();
        try {
            Bootstrap.install(tester.getApplication());
            var activePanel = new TestMessageOfTheDayPanel(
                    "panel", Optional.of(MESSAGE), DISPLAY_FROM);

            tester.startComponentInPage(
                    activePanel,
                    Markup.of("<div wicket:id=\"panel\"></div>"));

            tester.assertVisible("panel");
            tester.assertContains("&lt;strong&gt;Scheduled maintenance&lt;/strong&gt;");
            tester.executeAjaxEvent("panel:titleLink", "click");
            assertTrue(tester.getLastResponseAsString().contains(MESSAGE.detailHtml()));

            tester.executeAjaxEvent("panel:titleLink", "click");
            assertTrue(tester.getLastResponseAsString().contains(MESSAGE.detailHtml()));

            var expiredPanel = new TestMessageOfTheDayPanel(
                    "panel", Optional.of(MESSAGE), MESSAGE.displayUntil());
            tester.startComponentInPage(
                    expiredPanel,
                    Markup.of("<div wicket:id=\"panel\"></div>"));
            tester.assertInvisible("panel");
        } finally {
            tester.destroy();
        }
    }

    @Test
    void detailDialogRendersTrustedHtmlBody() {
        final WicketTester tester = new WicketTester();
        try {
            Bootstrap.install(tester.getApplication());
            var dialog = new MessageOfTheDayModalDialog("dialog");
            dialog.setVisible(true);
            dialog.addOrReplace(MessageOfTheDayPanel.newDetailLabel(
                    dialog.getContentId(), MESSAGE.detailHtml()));

            tester.startComponentInPage(
                    dialog,
                    Markup.of("<div wicket:id=\"dialog\"></div>"));

            tester.assertContains("<p>Trusted <a href=\"https://status.example.com\">detail</a></p>");
            var response = tester.getLastResponseAsString();
            assertTrue(response.contains("data-bs-keyboard=\"true\""));
            assertTrue(response.contains("data-bs-dismiss=\"modal\""));
        } finally {
            tester.destroy();
        }
    }

    @Test
    void detailDialogProvidesContentMarkup() throws IOException {
        final String markup;
        try (var input = MessageOfTheDayModalDialog.class
                .getResourceAsStream("MessageOfTheDayModalDialog.html")) {
            assertNotNull(input);
            markup = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertTrue(markup.contains("<wicket:extend>"));
        assertTrue(markup.contains("wicket:id=\"content\""));
    }

    @Test
    void detailDialogIsMovedOutsideTheFixedFooterStackingContext() {
        assertEquals(
                "document.body.appendChild(document.getElementById('detail-dialog'));",
                MessageOfTheDayPanel.moveDialogToDocumentBodyScript("detail-dialog"));
    }

    @Test
    void historyDropdownDefaultsToHiddenAndCanBeEnabled() throws NoSuchMethodException {
        var constructor = BookmarkedPages.class.getDeclaredConstructor(
                boolean.class, int.class, boolean.class);
        var defaultValue = constructor.getParameters()[2]
                .getAnnotation(DefaultValue.class);

        assertNotNull(defaultValue);
        assertArrayEquals(new String[] {"false"}, defaultValue.value());
        assertTrue(new BookmarkedPages(true, 15, true).showDropDownOnFooter());
    }

    @Test
    void activeBannerStylingIsComponentScoped() throws IOException {
        final String css;
        try (var input = MessageOfTheDayPanel.class
                .getResourceAsStream("MessageOfTheDayPanel.css")) {
            assertNotNull(input);
            css = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertTrue(css.contains(".motd-container"));
        assertTrue(css.contains("margin: .25rem .5rem"));
        assertTrue(css.contains("background-color: #dc3545"));
        assertTrue(css.contains("border-radius: .25rem"));
        assertTrue(css.contains("padding: .25rem .75rem"));
        assertTrue(css.contains("color: #fff !important"));
        assertTrue(css.contains("text-overflow: ellipsis"));
        assertTrue(css.contains("white-space: nowrap"));
    }

    @Test
    void footerMarkupAccommodatesHistoryAndMessageTogether() throws IOException {
        final String markup;
        try (var input = FooterPanel.class.getResourceAsStream("FooterPanel.html")) {
            assertNotNull(input);
            markup = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }

        assertTrue(markup.contains("wicket:id=\"breadcrumbs\""));
        assertTrue(markup.matches(
                "(?s).*<div class=\"navbar-nav flex-grow-1 motd-footer-item\">"
                + "\\s*<div class=\"flex-grow-1 motd-panel\""
                + "\\s*wicket:id=\"messageOfTheDay\"></div>.*"));
    }

    private static final class TestMessageOfTheDayPanel extends MessageOfTheDayPanel {

        private static final long serialVersionUID = 1L;

        private final Optional<MessageOfTheDay> candidate;
        private final Instant now;

        private TestMessageOfTheDayPanel(
                final String id,
                final Optional<MessageOfTheDay> candidate,
                final Instant now) {
            super(id);
            this.candidate = candidate;
            this.now = now;
        }

        @Override
        protected Optional<MessageOfTheDayProvider> lookupMessageProvider() {
            return Optional.of(() -> candidate);
        }

        @Override
        protected Instant currentInstant() {
            return now;
        }
    }

}
