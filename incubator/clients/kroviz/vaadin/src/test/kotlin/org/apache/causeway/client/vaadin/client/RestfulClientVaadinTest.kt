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
package org.apache.causeway.client.vaadin.client

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import org.apache.causeway.client.kroviz.client.RestfulClient
import org.apache.causeway.client.kroviz.client.RestfulClientException
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/**
 * Exercises [RestfulClientVaadin] against a tiny HTTP server that
 * requires Basic auth on every request, mirroring the backend, which
 * authenticates per request and establishes no session.
 */
class RestfulClientVaadinTest {

    private lateinit var server: HttpServer
    private val seenAuthorization = CopyOnWriteArrayList<String>()
    private lateinit var client: RestfulClient

    @BeforeEach
    fun startServer() {
        server = HttpServer.create(InetSocketAddress(0), 0)
        server.createContext("/") { exchange ->
            val auth = exchange.requestHeaders.getFirst("Authorization")
            val (code, body) = if (auth != null) {
                seenAuthorization += auth
                200 to """{"userName":"sven","roles":["Everyone"],"extensions":{}}"""
            } else {
                401 to """{"message":"Not authenticated"}"""
            }
            val bytes = body.toByteArray()
            exchange.sendResponseHeaders(code, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        client = RestfulClient(RestfulClientVaadin("http://localhost:${server.address.port}"))
    }

    @AfterEach
    fun stopServer() {
        server.stop(0)
    }

    @Test
    fun `requests before login are unauthenticated`() {
        val exception = assertThrows(RestfulClientException::class.java) {
            client.home()
        }
        assertEquals(401, exception.statusCode)
    }

    @OptIn(ExperimentalEncodingApi::class)
    @Test
    fun `subsequent requests carry the credentials from login`() {
        assertTrue(client.login("sven", "pw"))

        val restful = client.home()
        assertEquals("sven", restful.userName)

        val expected = "Basic " + Base64.Default.encode("sven:pw".encodeToByteArray())
        // the login probe, then home() - both must carry the token
        assertEquals(listOf(expected, expected), seenAuthorization)
    }
}