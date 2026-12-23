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

import com.vaadin.flow.component.UI
import com.vaadin.flow.component.button.Button
import com.vaadin.flow.component.card.Card
import com.vaadin.flow.component.grid.Grid
import com.vaadin.flow.component.html.H1
import com.vaadin.flow.component.html.H2
import com.vaadin.flow.component.html.Span
import com.vaadin.flow.component.notification.Notification
import com.vaadin.flow.component.orderedlayout.HorizontalLayout
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.router.Route
import com.vaadin.flow.theme.Theme
import com.vaadin.flow.server.VaadinSession
import org.apache.causeway.client.kroviz.client.RestfulClient
import org.apache.causeway.client.kroviz.to.Link
import org.apache.causeway.client.kroviz.client.vm.ActionResultVM
import org.apache.causeway.client.kroviz.client.vm.ActionVM
import org.apache.causeway.client.kroviz.client.vm.CollectionItem
import org.apache.causeway.client.kroviz.client.vm.CollectionVM
import org.apache.causeway.client.kroviz.client.vm.ObjectVM
import org.apache.causeway.client.kroviz.client.vm.PropertyVM

/**
 * Renders an [ObjectVM]: the title, the properties as a grid, each
 * collection as a grid and the actions as buttons.
 *
 * The object to display is carried as a [VaadinSession] attribute
 * ([OBJECT_URL_ATTR]); navigate to it with [open].  The absolute
 * RESTful URL of the backend object does not need to be a valid
 * route of the Vaadin application this way.
 */
@Route("object")
@Theme("vaadin")
class ObjectView internal constructor(
    private val restfulClient: RestfulClient,
    private val vm: ObjectVM?
) : VerticalLayout() {

    init {
        setSizeFull()
        if (vm != null) {
            render(vm)
        } else {
            val url = VaadinSession.getCurrent()?.getAttribute(OBJECT_URL_ATTR) as? String
            if (url.isNullOrBlank()) {
                add(H1("Kroviz"))
                add(Span("Select an object from the menu or from a collection."))
            } else {
                render(restfulClient.fetchObject(url))
            }
        }
    }

    /** The no-argument constructor used by the Vaadin router. */
    constructor() : this(currentClient(), null)

    private fun render(vm: ObjectVM) {
        add(H1(vm.title))
        if (vm.domainType.isNotBlank()) add(Span(vm.domainType))
        if (vm.hasNoMembers) {
            add(Span("This object has no properties, actions or collections."))
            return
        }
        if (vm.properties.isNotEmpty()) add(propertiesCard(vm.properties))
        vm.collections.forEach { add(collectionCard(it)) }
        if (vm.actions.isNotEmpty()) add(actionsCard(vm.actions))
    }

    private fun propertiesCard(properties: List<PropertyVM>): Card = Card().apply {
        setTitle(H2("Properties"))
        val grid = Grid(PropertyVM::class.java)
        grid.addColumn { property -> property.name }.setHeader("Property")
        grid.addColumn { property -> displayValue(property) }.setHeader("Value")
        grid.addColumn { property -> property.type }.setHeader("Type").setFlexGrow(1)
        grid.setItems(properties)
        add(grid)
    }

    private fun collectionCard(collection: CollectionVM): Card = Card().apply {
        setTitle(H2(collection.name))
        val grid = Grid(CollectionItem::class.java)
        grid.addColumn { item -> item.title }.setHeader("Item")
        grid.setItems(collection.items)
        grid.addItemClickListener { event ->
            val href = event.item.href
            if (href.isNotBlank()) open(href)
        }
        add(grid)
    }

    private fun actionsCard(actions: List<ActionVM>): Card = Card().apply {
        setTitle(H2("Actions"))
        val buttons = HorizontalLayout().apply {
            style.set("flex-wrap", "wrap")
        }
        actions.forEach { action ->
            val label = action.friendlyName.ifEmpty { action.name }
            buttons.add(Button(label) { invokeAction(action) })
        }
        add(buttons)
    }

    private fun invokeAction(action: ActionVM) {
        try {
            val arguments = if (action.detailsUrl.isNotEmpty()) {
                restfulClient.actionArguments(action.detailsUrl)
            } else {
                action.arguments
            }
            when {
                arguments.isEmpty() -> runAction(action, null)
                else -> ActionPromptDialog(restfulClient, action, arguments) { result ->
                    handleActionResult(result)
                }.open()
            }
        } catch (e: Exception) {
            Notification.show("Could not load the arguments of action '${action.name}': ${e.message}")
        }
    }

    private fun runAction(action: ActionVM, argumentsJson: String?) {
        try {
            handleActionResult(restfulClient.invoke(action.invokeUrl, argumentsJson))
        } catch (e: Exception) {
            Notification.show("Action '${action.name}' failed: ${e.message}")
        }
    }

    private fun handleActionResult(result: ActionResultVM) {
        when (result) {
            is ActionResultVM.ObjectResult ->
                open(result.objectVM.objectId)
            is ActionResultVM.ScalarResult ->
                Notification.show("Result: ${result.value}")
            is ActionResultVM.VoidResult ->
                Notification.show("Done.")
            is ActionResultVM.ListResult ->
                Notification.show("The action returned a list of objects.")
        }
    }

    companion object {
        /** [VaadinSession] attribute key of the absolute RESTful URL of the object to display. */
        const val OBJECT_URL_ATTR = "kroviz.objectUrl"

        /** The [RestfulClient] stored in the current [VaadinSession]. */
        internal fun currentClient(): RestfulClient =
            VaadinSession.getCurrent()?.getAttribute(BootstrapLayout.CLIENT_ATTR) as? RestfulClient
                ?: throw IllegalStateException("No RestfulClient stored in the VaadinSession under '${BootstrapLayout.CLIENT_ATTR}'")

        /** Navigates to this view, displaying the object at [url]. */
        fun open(url: String) {
            VaadinSession.getCurrent()?.setAttribute(OBJECT_URL_ATTR, url)
            UI.getCurrent()?.navigate("/object")
        }

        /** The display value of a [PropertyVM], links by their title. */
        fun displayValue(property: PropertyVM): String = when (val v = property.value) {
            null -> "-"
            is Link -> v.title.ifEmpty { "(link)" }
            is String -> v
            else -> v.toString()
        }
    }
}