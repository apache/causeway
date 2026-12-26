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

package org.apache.causeway.viewer.wicket.viewer.test.harness;

import java.util.ArrayList;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.apache.wicket.Component;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.function.ThrowingConsumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.apache.causeway.commons.collections.Can;
import org.apache.causeway.core.metamodel.context.HasMetaModelContext;
import org.apache.causeway.core.metamodel.context.MetaModelContext;
import org.apache.causeway.core.metamodel.object.ManagedObject;
import org.apache.causeway.viewer.wicket.model.util.PageParameterUtils;
import org.apache.causeway.viewer.wicket.ui.components.attributes.AttributeFragmentFactory.FieldFrame;
import org.apache.causeway.viewer.wicket.ui.components.attributes.AttributeFragmentFactory.RegularFrame;
import org.apache.causeway.viewer.wicket.ui.pages.obj.DomainObjectPage;

import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;

/**
 * Renders the DomainObjectPage for a domain object, and asserts on the
 * rendered page and components.
 *
 * <p>
 *     Ported from the regressiontests harness
 *     (Configuration_usingWicket.DomainObjectPageTester), generalized: the
 *     domain-specific assertion helpers of the original are left behind, the
 *     generic mechanics are kept.
 * </p>
 */
public class DomainObjectPageTester
extends WicketTester
implements HasMetaModelContext {

    public DomainObjectPageTester(final MetaModelContext mmc) {
        super(WicketApplication_forTesting.create(mmc));
    }

    public org.apache.wicket.request.mapper.parameter.PageParameters createPageParameters(final Object entityOrVm) {
        final ManagedObject domainObject = getObjectManager().adapt(entityOrVm);
        return PageParameterUtils.createPageParametersForObject(domainObject);
    }

    public void assertPageTitle(final String expectedLabel) {
        assertLabel("pageTitle", expectedLabel);
    }

    public void assertHeaderBrandText(final String expectedLabel) {
        assertLabel("header:applicationName:brandText", expectedLabel);
    }

    /**
     * The rendered HTML of the last full (non-ajax) response, for content assertions.
     */
    public String lastResponseHtml() {
        return getLastResponseAsString();
    }

    public void assertHtmlContains(final String needle) {
        assertTrue(lastResponseHtml().contains(needle),
                () -> "expected rendered HTML to contain: " + needle);
    }

    public void assertHtmlNotContains(final String needle) {
        assertTrue(!lastResponseHtml().contains(needle),
                () -> "expected rendered HTML NOT to contain: " + needle);
    }

    @RequiredArgsConstructor
    public static class PropertyPath {
        private final String id;
        public String id() {
            return id;
        }
        public String editLink() {
            return id + ":scalarTypeContainer:scalarIfRegular:container-fieldFrame"
                    + ":scalarValueInlinePromptLink";
        }
        public String editInlineForm() {
            return id + ":scalarTypeContainer:scalarIfRegularInlinePromptForm:inputForm";
        }
        public String scalarField() {
            return "property:attributeNameAndValue:scalarTypeContainer:scalarIfRegular:"
                    + RegularFrame.FIELD.getContainerId() + ":"
                    + FieldFrame.SCALAR_VALUE_CONTAINER.getContainerId() + ":scalarValue";
        }
        public String editInlinePromptFormOk() {
            return editInlineForm() + ":okButton";
        }
    }

    @SneakyThrows
    public void assertPropertyValue(final String path, final ThrowingConsumer<ManagedObject> checker) {
        Component component = getComponentFromLastRenderedPage(path);
        ManagedObject adapter = (ManagedObject)component.getDefaultModelObject();
        checker.accept(adapter);
    }

    public void dumpComponentTree(final Predicate<Component> filter) {
        getLastRenderedPage().visitChildren((component, visit) -> {
            if(filter.test(component)) {

                var inversePath = new ArrayList<String>();
                var comp = component;

                while(comp!=null) {
                    inversePath.add(comp.getId());
                    comp = comp.getParent();
                }

                var path = Can.ofCollection(inversePath)
                .reverse()
                .stream()
                .skip(1L)
                .collect(Collectors.joining(":"));

                System.err.printf("comp[%s]: %s -> %s: %s%n",
                        path, component, component.getClass().getSimpleName(),
                        component.getDefaultModelObjectAsString());
            }
        });
    }

    /**
     * Renders the DomainObjectPage.
     */
    public DomainObjectPage startDomainObjectPage(final org.apache.wicket.request.mapper.parameter.PageParameters pageParameters) {
        var domainObjectPage = DomainObjectPage.forPageParameters(pageParameters);
        var startedPage = startPage(domainObjectPage);
        assertRenderedPage(DomainObjectPage.class);
        return startedPage;
    }

}
