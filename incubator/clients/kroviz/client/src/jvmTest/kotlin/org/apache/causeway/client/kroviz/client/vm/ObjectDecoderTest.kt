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
package org.apache.causeway.client.kroviz.client.vm

import org.apache.causeway.client.kroviz.snapshots.demo2_0_0.OBJECT_COLLECTION
import org.apache.causeway.client.kroviz.snapshots.demo2_0_0.PRIMITIVES
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ObjectDecoderTest {

    @Test
    fun decodesObjectRepresentation() {
        val vm = ObjectDecoder().decodeObject(PRIMITIVES.str)

        assertEquals("Primitives Demo", vm.title)
        assertEquals("demo.Primitives", vm.domainType)
        assertNotNull(vm.objectId)
        assertTrue(vm.objectId.startsWith("http://localhost:8080/restful/objects/demo.Primitives/AR-"))

        assertEquals(17, vm.properties.size)

        val shortP = vm.properties.first { it.name == "javaLangShort" }
        // 32767 on the wire; the custom Value serializer decodes numerics as Long
        assertEquals(32767L, shortP.value)
        // no disabledReason on the wire, hence the member is read/write
        assertFalse(shortP.isReadOnly)
        assertNull(shortP.linkHref)

        val description = vm.properties.first { it.name == "description" }
        assertTrue(description.value is String)

        // the fixture has at least one property with a null value
        assertTrue(vm.properties.any { it.value == null })

        // the calculateXxx members of the fixture are actions, each with a
        // details link (used to fetch the action's parameters)
        assertTrue(vm.actions.isNotEmpty())
        vm.actions.forEach {
            assertTrue(it.detailsUrl.isNotEmpty(), "action ${it.name} without details link")
        }
    }

    @Test
    fun decodesCollectionRepresentation() {
        val vm = ObjectDecoder().decodeCollection(OBJECT_COLLECTION.str)

        assertEquals("entities", vm.name)
        assertEquals(2, vm.items.size)

        val first = vm.items.first()
        assertEquals("StringJDO entity: Hello", first.title)
        assertTrue(first is CollectionItem.LinkItem)
        assertNotNull(first.href)
    }
}