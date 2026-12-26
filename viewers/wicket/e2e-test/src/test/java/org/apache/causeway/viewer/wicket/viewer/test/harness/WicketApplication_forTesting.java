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

import org.apache.wicket.IPageFactory;
import org.apache.wicket.Page;
import org.apache.wicket.ThreadContext;
import org.apache.wicket.markup.head.ResourceAggregator;
import org.apache.wicket.markup.head.filter.JavaScriptFilteredIntoFooterHeaderResponse;
import org.apache.wicket.protocol.http.WebApplication;
import org.apache.wicket.settings.DebugSettings.ClassOutputStrategy;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import de.agilecoders.wicket.core.Bootstrap;
import de.agilecoders.wicket.core.settings.BootstrapSettings;
import de.agilecoders.wicket.core.settings.IBootstrapSettings;

import org.apache.causeway.core.metamodel.context.MetaModelContext;
import org.apache.causeway.viewer.wicket.model.models.PageType;
import org.apache.causeway.viewer.wicket.ui.app.registry.ComponentFactoryRegistry;
import org.apache.causeway.viewer.wicket.ui.app.registry.HasComponentFactoryRegistry;
import org.apache.causeway.viewer.wicket.ui.pages.PageClassRegistry;
import org.apache.causeway.viewer.wicket.ui.pages.obj.DomainObjectPage;
import org.apache.causeway.viewer.wicket.viewer.integration.RehydrationHandler;

/**
 * A minimal Wicket application for in-process end-to-end testing.
 *
 * <p>
 *     Ported from the regressiontests harness
 *     (Configuration_usingWicket.WicketApplication_forTesting): resolves the
 *     ComponentFactoryRegistry and PageClassRegistry from the MetaModelContext,
 *     installs the Bootstrap theme, and makes the DomainObjectPage bookmarkable
 *     via PageFactory_forTesting.
 *     The production CausewayWicketApplication is deliberately not used;
 *     the servlet-context bootstrap is not needed to exercise the page stack.
 * </p>
 */
@RequiredArgsConstructor
public class WicketApplication_forTesting
extends WebApplication
implements
    HasComponentFactoryRegistry {
    private static final long serialVersionUID = 1L;

    public static WicketApplication_forTesting create(final MetaModelContext mmc) {
        var wicketApplication = new WicketApplication_forTesting(mmc);
        ThreadContext.setApplication(wicketApplication);
        return wicketApplication;
    }

    @Override
    protected void init() {
        super.init();
        getCspSettings().blocking().disabled();
        final IBootstrapSettings settings = new BootstrapSettings();
        settings.setDeferJavascript(false);
        Bootstrap.install(this, settings);
        getHeaderResponseDecorators().add(response ->
            new ResourceAggregator(new JavaScriptFilteredIntoFooterHeaderResponse(response, "footerJS")));
        getDebugSettings().setComponentUseCheck(false);
        getDebugSettings()
            .setComponentPathAttributeName("wicket-tester-path")
            .setOutputMarkupContainerClassNameStrategy(ClassOutputStrategy.HTML_COMMENT);
    }

    @Getter
    private final MetaModelContext metaModelContext;

    @Getter(lazy=true)
    private final ComponentFactoryRegistry componentFactoryRegistry =
            metaModelContext.lookupServiceElseFail(ComponentFactoryRegistry.class);

    @Getter(lazy=true)
    private final PageClassRegistry pageClassRegistry =
            metaModelContext.lookupServiceElseFail(PageClassRegistry.class);

    @Override
    public Class<? extends Page> getHomePage() {
        return getPageClassRegistry().getPageClass(PageType.HOME);
    }

    @Override
    protected IPageFactory newPageFactory() {
        return new PageFactory_forTesting(super.newPageFactory());
    }

    @Override
    protected void internalInit() {
        super.internalInit();
        getRequestCycleListeners().add(new RehydrationHandler());
    }

}
