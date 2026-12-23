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
package org.apache.causeway.client.kroviz.client

import org.apache.causeway.client.kroviz.client.transport.Transport
import org.apache.causeway.client.kroviz.client.transport.TransportResponse
import org.apache.causeway.client.kroviz.client.vm.ActionResultVM
import org.apache.causeway.client.kroviz.snapshots.demo2_0_0.MENUBARS
import org.apache.causeway.client.kroviz.snapshots.demo2_0_0.OBJECT_COLLECTION
import org.apache.causeway.client.kroviz.snapshots.demo2_0_0.PRIMITIVES
import org.apache.causeway.client.kroviz.snapshots.demo2_0_0.RESTFUL
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * A [Transport] backed by an in-memory table of URL to response,
 * to exercise [RestfulClient] without a network.
 */
private class FixtureTransport(private val bodies: Map<String, Pair<Int, String>>) : Transport() {

    val requested = mutableListOf<String>()
    var loginCalled = false
        private set

    override fun request(
        method: String,
        url: String,
        body: String?,
        headers: Map<String, String>
    ): TransportResponse {
        requested += "$method $url"
        val (statusCode, responseBody) = bodies[url] ?: return TransportResponse(404, "", "not found")
        return TransportResponse(statusCode, responseBody)
    }

    override fun login(username: String, password: String): Boolean {
        loginCalled = true
        return true
    }
}

class RestfulClientTest {

    private fun resp(status: Int, body: String): Pair<Int, String> = status to body

    private val bodies = mapOf(
        "/" to resp(200, RESTFUL.str),
        "/menuBars" to resp(200, MENUBARS.str),
        "/object" to resp(200, PRIMITIVES.str),
        "/collection" to resp(200, OBJECT_COLLECTION.str),
        "/error" to resp(500, """{"httpStatusCode":500,"message":"boom"}""")
    )
    private val transport = FixtureTransport(bodies)
    private val client = RestfulClient(transport)

    @Test
    fun homeDecodesUser() {
        val restful = client.home()
        assertEquals("sven", restful.userName)
    }

    @Test
    fun menubarsDecodes() {
        val menubars = client.menubars()
        assertTrue(menubars.primary.menu.isNotEmpty())
    }

    @Test
    fun objectAndCollectionDecode() {
        val objectVM = client.fetchObject("/object")
        assertEquals("Primitives Demo", objectVM.title)

        val collectionVM = client.collection("/collection")
        assertEquals("entities", collectionVM.name)
        assertTrue(collectionVM.items.isNotEmpty())
    }

    @Test
    fun errorResponseThrowsWithMessage() {
        val exception = assertThrows(RestfulClientException::class.java) {
            client.fetchObject("/error")
        }
        assertEquals(500, exception.statusCode)
        assertNotNull(exception.httpError)
        assertEquals("boom", exception.message)
    }

    @Test
    fun unknownUrlThrows() {
        val exception = assertThrows(RestfulClientException::class.java) {
            client.fetchObject("/nope")
        }
        assertEquals(404, exception.statusCode)
    }

    @Test
    fun voidActionResultDecodes() {
        // action result bodies: an empty body means void
        val vm = client.decoder.decodeActionResult("")
        assertTrue(vm is ActionResultVM.VoidResult)
    }
}