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
package org.apache.causeway.client.vaadin

import com.vaadin.flow.component.page.AppShellConfigurator
import com.vaadin.flow.theme.Theme
import org.apache.causeway.client.kroviz.client.RestfulClient
import org.apache.causeway.client.vaadin.client.RestfulClientVaadin
import org.apache.causeway.client.vaadin.ui.BootstrapLayout
import org.springframework.boot.SpringApplication
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer
import org.springframework.context.annotation.Bean

/**
 * Entry point of the Vaadin based JVM client for Apache Causeway.
 *
 * Run with `./gradlew :vaadin:bootRun` (or the packaged jar) and
 * open http://localhost:9000/.  The client talks to the backend
 * whose RESTful Objects endpoint is configured via the
 * `CAUSEWAY_BASE_URL` environment variable (or `causeway.baseUrl`
 * property), defaulting to `http://localhost:8080/restful`.
 */
@SpringBootApplication
@Theme("vaadin")
class KrovizVaadinApplication : SpringBootServletInitializer(), AppShellConfigurator {

    companion object {
        @JvmStatic
        fun main(args: Array<String>) {
            SpringApplication.run(KrovizVaadinApplication::class.java, *args)
        }
    }

    /**
     * The shared [RestfulClient] backed by the JVM transport.  Each
     * [BootstrapLayout] (i.e. each browser session) gets one instance
     * that it stores in its `VaadinSession`.
     */
    @Bean
    fun restfulClientProvider(): () -> RestfulClient = {
        val baseUrl = System.getenv(RestfulClientVaadin.CAUSEWAY_BASE_URL)
            ?: RestfulClientVaadin.DEFAULT_BASE_URL
        RestfulClient(RestfulClientVaadin(baseUrl))
    }

    @Bean
    fun restfulClient(restfulClientProvider: () -> RestfulClient): RestfulClient =
        restfulClientProvider()
}