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

package org.apache.causeway.viewer.wicket.viewer.test.scenarios;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import org.apache.wicket.ajax.AjaxEventBehavior;

import org.apache.causeway.applib.services.bookmark.Bookmark;
import org.apache.causeway.viewer.wicket.model.util.PageParameterUtils;
import org.apache.causeway.viewer.wicket.ui.panels.PromptFormAbstract;
import org.apache.causeway.viewer.wicket.viewer.test.Abstract_IntegTest;
import org.apache.causeway.viewer.wicket.viewer.test.harness.DomainObjectPageTester.PropertyPath;

/**
 * Scenario tests pinning the Wicket viewer behaviour with respect to member
 * consent and interaction (CAUSEWAY-4086 phase 5).
 *
 * <p>
 *     Pins, in the manner that the hull phase-5 adoption must preserve:
 *     <ul>
 *         <li>member-level visibility: a member hidden via annotation is not
 *             listed at all; a member hidden imperatively (hideXxx) is listed,
 *             but its value is not disclosed;</li>
 *         <li>inline property editing: the value is written through the
 *             negotiation stack;</li>
 *         <li>action invocation: a parameterless action is invoked directly,
 *             and the change is persisted.</li>
 *     </ul>
 * </p>
 */
class MemberInteraction_IntegTest extends Abstract_IntegTest {

    // The property member order, as rendered for the Archive fixture:
    // 1=Confidential, 2=Content, 3=Id, 4=Label, 5=Secret Note (hidden imperatively);
    // Internal Code (hidden via annotation) is not listed at all.
    private static final String PROPERTY_BASE = "theme:domainObjectContainer:domainObject:rows:2"
            + ":rowContents:1:col:rows:1:rowContents:1:col:rows:1:rowContents:1:col"
            + ":fieldSets:1:memberGroup:properties";
    private static final String CONTENT_PROPERTY = PROPERTY_BASE + ":2:property";
    private static final String LABEL_PROPERTY = PROPERTY_BASE + ":4:property";

    // The action links, in alphabetical order: 0=Merge, 1=Rename, 2=Seal.
    private static final String ACTION_LINK_BASE = "theme:domainObjectContainer:domainObject:rows:1"
            + ":rowContents:1:col:objectHeaderPanel:objectActions:additionalLinkList:additionalLinkItem";
    private static final String SEAL_ACTION_LINK = ACTION_LINK_BASE + ":2:actionLink";
    private static final String SEAL_ACTION_LINK_TITLE = SEAL_ACTION_LINK + ":additionalLinkTitle";

    private Bookmark createVisibleArchive() {
        return call(() -> {
            var archive = archiveRepository.create("Public Archive", "Visible content", false);
            return bookmarkService.bookmarkFor(archive).orElseThrow();
        });
    }

    @Test
    void hidden_member_values_are_not_disclosed() {

        // given
        Bookmark bookmark = createVisibleArchive();

        // when / then
        run(() -> {
            wktTester.startDomainObjectPage(PageParameterUtils.createPageParametersForBookmark(bookmark));

            // a member hidden via annotation is not listed at all
            wktTester.assertHtmlNotContains("Internal Code");
            wktTester.assertHtmlNotContains("INTERNAL_CODE_VALUE");

            // a member hidden imperatively is listed, but its value is not disclosed
            wktTester.assertHtmlNotContains("CONFIDENTIAL_MEMBER_VALUE");

            // visible members are rendered
            wktTester.assertHtmlContains("Visible content");
            wktTester.assertHtmlContains("Public Archive");
        });
    }

    @Test
    void visible_property_can_be_edited_inline() {

        // given
        Bookmark bookmark = createVisibleArchive();
        var labelProp = new PropertyPath(LABEL_PROPERTY);

        // when - open the inline edit prompt
        run(() -> {
            wktTester.startDomainObjectPage(PageParameterUtils.createPageParametersForBookmark(bookmark));
            wktTester.assertBehavior(labelProp.editLink(), AjaxEventBehavior.class);
            wktTester.executeAjaxEvent(labelProp.editLink(), "click");
            wktTester.assertComponent(labelProp.editInlineForm(), PromptFormAbstract.class);
        });

        // and - submit a new value, and confirm
        run(() -> {
            var form = wktTester.newFormTester(labelProp.editInlineForm());
            form.setValue(labelProp.scalarField(), "Renamed By Edit");
            form.submit();
        });
        run(() -> {
            wktTester.executeAjaxEvent(labelProp.editInlinePromptFormOk(), "click");
        });

        // then - the new value is rendered, and the page title reflects it
        run(() -> {
            wktTester.assertPageTitle("Renamed By Edit");
            wktTester.assertHtmlContains("Renamed By Edit");
        });

        // and - the change is persisted
        String persistedLabel = call(() -> archiveRepository.findAll().get(0).getLabel());
        assertEquals("Renamed By Edit", persistedLabel);
    }

    @Test
    void seal_action_is_executed() {

        // given
        Bookmark bookmark = createVisibleArchive();

        // when - the parameterless action is invoked directly
        run(() -> {
            wktTester.startDomainObjectPage(PageParameterUtils.createPageParametersForBookmark(bookmark));
            wktTester.assertLabel(SEAL_ACTION_LINK_TITLE, "Seal");
            wktTester.clickLink(SEAL_ACTION_LINK);
        });

        // then - the action took effect: the content was sealed
        run(() -> {
            wktTester.assertHtmlContains("Visible content [SEALED]");
        });

        // and - the change is persisted
        String persistedContent = call(() -> archiveRepository.findAll().get(0).getContent());
        assertEquals("Visible content [SEALED]", persistedContent);
    }

}
