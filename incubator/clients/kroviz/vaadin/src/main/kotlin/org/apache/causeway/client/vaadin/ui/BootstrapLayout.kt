/*
 *  Licensed to the Apache Software Foundation (ASF) under one or more
 *  contributor license agreements.  See the NOTICE file distributed with
 *  this work for additional information regarding copyright ownership.
 *  The ASF licenses this file to you under the Apache License, Version 2.0
 *  (the "License"); you may not use this file except in compliance with
 *  the License.  You may obtain a copy of the License at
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
package org.apache.causeway.client.vaadin.ui

import com.vaadin.flow.component.Component
import com.vaadin.flow.component.button.Button
import com.vaadin.flow.component.card.Card
import com.vaadin.flow.component.applayout.AppLayout
import com.vaadin.flow.component.html.Div
import com.vaadin.flow.component.html.H1
import com.vaadin.flow.component.html.H2
import com.vaadin.flow.component.html.Paragraph
import com.vaadin.flow.component.html.Span
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.component.textfield.PasswordField
import com.vaadin.flow.component.textfield.TextField
import com.vaadin.flow.router.Route

import com.vaadin.flow.server.VaadinSession
import org.apache.causeway.client.kroviz.client.RestfulClient
import org.apache.causeway.client.kroviz.client.RestfulClientException
import org.apache.causeway.client.kroviz.to.Restful
import org.apache.causeway.client.kroviz.to.mb.Menubars

/**
 * The root layout of the Vaadin client.
 *
 * Reads the [RestfulClient] from the [VaadinSession], probes the backend's
 * home URL and either renders the application (user name in the navbar,
 * menubars in the drawer, welcome card in the content area), a basic
 * login form (when not authenticated) or an error card (when the
 * backend cannot be reached at all).
 *
 * The menubar service actions are buttons that open [ObjectView] with
 * the absolute RESTful URL of the backend object.
 */
@Route("")
class BootstrapLayout : AppLayout() {

    private val restfulClient: RestfulClient

    /** The content area of the [AppLayout] (the router content slot). */
    private val contentArea = Div().apply { setSizeFull() }

    init {
        restfulClient = client()
        content = contentArea
        addToNavbar(H1("Kroviz"))
        renderContent()
    }

    /**
     * Probes the backend's home URL and renders the application, a login
     * form (401) or an error card (backend not reachable).
     */
    private fun renderContent() {
        val home: Restful? = try {
            restfulClient.home()
        } catch (e: RestfulClientException) {
            if (e.statusCode == 401) null else throw e
        } catch (e: Exception) {
            // network-level failure, e.g. the backend is not (yet) running
            contentArea.add(buildError(e))
            return
        }

        if (home == null) {
            contentArea.add(buildLogin())
        } else {
            home.userName?.let { addToNavbar(Span("Signed in as $it")) }
            buildDrawer()
            contentArea.add(buildWelcome())
        }
    }

    /** The [RestfulClient] stored in the current [VaadinSession] (seeded if necessary). */
    private fun client(): RestfulClient = RestfulClientSession.current()

    /** Renders the menubar service actions as links in the drawer. */
    private fun buildDrawer() {
        val container = Div().apply { className = "kroviz-drawer" }
        val menubars: Menubars? = runCatching { restfulClient.menubars() }.getOrNull()
        menubars?.let { mb ->
            listOf(mb.primary, mb.secondary, mb.tertiary).forEach { entry ->
                entry.menu.forEach { menu ->
                    menu.section.forEach { section ->
                        section.serviceAction.forEach { sa ->
                            val label = sa.named ?: sa.id
                            val href = sa.link?.href
                            if (!label.isNullOrBlank() && !href.isNullOrBlank()) {
                                container.add(Button(label) { ObjectView.open(href) })
                            }
                        }
                    }
                }
            }
        }
        if (container.element.childCount == 0) {
            container.add(Paragraph("No menu actions available."))
        }
        addToDrawer(container)
    }

    private fun buildWelcome(): Component = Card().apply {
        setSizeFull()
        setTitle(H2("Apache Causeway"))
        add(
            Paragraph("Welcome to Kroviz, the Vaadin client for Apache Causeway. " +
                    "Choose an action from the menu to open an object.")
        )
    }

    /** A card shown when the backend cannot be reached at all (not just unauthenticated). */
    private fun buildError(cause: Exception): Component = Card().apply {
        className = "kroviz-error"
        setTitle(H2("Cannot reach the Causeway backend"))
        add(Paragraph("The UI cannot connect to the backend. Check that it is running, " +
                "or set the CAUSEWAY_BASE_URL environment variable."))
        cause.message?.let { add(Paragraph(it)) }
    }

    private fun buildLogin(): Component = VerticalLayout().apply {
        className = "kroviz-login"
        width = "400px"
        add(H2("Log in to Apache Causeway"))
        val username = TextField("Username")
        val password = PasswordField("Password")
        val error = Span()
        val submit = Button("Log in") {
            try {
                if (restfulClient.login(username.value, password.value)) {
                    refreshAfterLogin()
                } else {
                    error.text = "Login failed: wrong user or password"
                }
            } catch (e: Exception) {
                error.text = "Login failed: ${e.message}"
            }
        }
        add(username, password, error, submit)
    }

    private fun refreshAfterLogin() {
        val home = restfulClient.home()
        home.userName?.let { addToNavbar(Span("Signed in as $it")) }
        buildDrawer()
        contentArea.removeAll()
        contentArea.add(buildWelcome())
    }

    companion object {
        /** [VaadinSession] attribute key of the per-session [RestfulClient]. */
        const val CLIENT_ATTR = "kroviz.client"
    }
}