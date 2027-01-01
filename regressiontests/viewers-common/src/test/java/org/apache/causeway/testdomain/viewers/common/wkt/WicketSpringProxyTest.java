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
package org.apache.causeway.testdomain.viewers.common.wkt;

import jakarta.inject.Inject;

import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.util.tester.WicketTester;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockServletContext;
import org.springframework.web.context.WebApplicationContext;

import org.apache.causeway.testdomain.conf.Configuration_headless;
import org.apache.causeway.testdomain.conf.Configuration_usingWicket;
import org.apache.causeway.viewer.wicket.viewer.wicketapp.CausewayWicketApplication;

@SpringBootTest(classes = {
        Configuration_headless.class,
        Configuration_usingWicket.class,
        WicketSpringProxyTest.TestService.class
})
class WicketSpringProxyTest {

    // A concrete class exercises Wicket's Byte Buddy proxy rather than a JDK interface proxy.
    public static class TestService {
        public TestService target() {
            return this;
        }
    }

    static class ServiceLabel extends Label {
        private static final long serialVersionUID = 1L;

        @Inject TestService service;

        ServiceLabel() {
            super("label", "test");
        }
    }

    @Inject private WebApplicationContext context;

    @Test
    void concreteServiceProxySurvivesComponentSerialization() {
        // given
        var servletContext = new MockServletContext();
        servletContext.setAttribute(WebApplicationContext.ROOT_WEB_APPLICATION_CONTEXT_ATTRIBUTE, context);
        var application = new CausewayWicketApplication();
        var tester = new WicketTester(application, servletContext);
        try {
            var service = context.getBean(TestService.class);
            var label = new ServiceLabel();
            assertNotSame(service, label.service);
            assertSame(service, label.service.target());

            // when
            var serializer = application.getFrameworkSettings().getSerializer();
            var restored = (ServiceLabel) serializer.deserialize(serializer.serialize(label));

            // then
            assertSame(service, restored.service.target());
        } finally {
            tester.destroy();
        }
    }
}
