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

import com.vaadin.flow.component.grid.Grid
import org.apache.causeway.client.kroviz.client.RestfulClient
import org.apache.causeway.client.kroviz.client.vm.CollectionItem
import org.apache.causeway.client.kroviz.client.vm.CollectionVM
import org.apache.causeway.client.kroviz.client.vm.ObjectVM
import org.apache.causeway.client.kroviz.client.vm.PropertyVM
import org.apache.causeway.client.kroviz.to.Link
import org.apache.causeway.client.vaadin.FixtureRestfulClient
import org.apache.causeway.client.vaadin.resp
import org.apache.causeway.client.kroviz.snapshots.demo2_0_0.PRIMITIVES
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ObjectViewTest {

    @Test
    fun rendersPropertiesOfPrimitives() {
        val transport = FixtureRestfulClient(
            mapOf("/objects/primitives" to resp(200, PRIMITIVES.str))
        )
        val client = RestfulClient(transport)
        val vm = client.fetchObject("/objects/primitives")

        val view = ObjectView(client, vm)

        assertTrue(view.toStringTree().contains("Primitives Demo"))
        val grid = view.descendants().filterIsInstance<Grid<PropertyVM>>().first()
        assertEquals(17, grid.items.size)
        assertTrue(grid.items.any { it.name == "javaLangShort" })
        assertEquals("32767", ObjectView.displayValue(grid.items.first { it.name == "javaLangShort" }))
    }

    @Test
    fun rendersCollectionItems() {
        val client = RestfulClient(FixtureRestfulClient(emptyMap()))
        val vm = ObjectVM(
            title = "Things",
            objectId = "/restful/objects/42",
            domainType = "demo.Thing",
            collections = listOf(
                CollectionVM(
                    name = "Entities",
                    elementType = "object",
                    items = listOf(
                        CollectionItem.LinkItem("One", "/restful/objects/1"),
                        CollectionItem.LinkItem("Two", "/restful/objects/2")
                    )
                )
            )
        )

        val grid = ObjectView(client, vm)
            .descendants()
            .filterIsInstance<Grid<CollectionItem>>()
            .first()

        assertEquals(2, grid.items.size)
        assertEquals("One", grid.items.first().title)
    }

    @Test
    fun displayValueRendersLinksByTitle() {
        assertEquals(
            "Alice",
            ObjectView.displayValue(
                PropertyVM(name = "owner", type = "demo.Person", value = Link(href = "/u", title = "Alice"), isReadOnly = true)
            )
        )
        assertEquals("-", ObjectView.displayValue(PropertyVM(name = "none", type = "demo.Person", value = null, isReadOnly = true)))
        assertEquals("42", ObjectView.displayValue(PropertyVM(name = "n", type = "java.lang.Integer", value = 42, isReadOnly = false)))
    }
}