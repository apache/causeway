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
package org.apache.causeway.client.kroviz.client.transport

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * A [Transport] that records the headers it is asked to send and
 * answers 401 unless the request carries an `Authorization` header
 * (like a backend that authenticates each request individually).
 */
private class RecordingTransport : Transport() {

    /** when true, every request is answered with 401 */
    var reject = false

    val seenHeaders = mutableListOf<Map<String, String>>()

    override fun request(
        method: String,
        url: String,
        body: String?,
        headers: Map<String, String>
    ): TransportResponse {
        seenHeaders += headers
        return if (reject || headers["Authorization"] == null) {
            TransportResponse(401, "", "Not authenticated")
        } else {
            TransportResponse(200, "")
        }
    }
}

/**
 * The base [Transport.login] contract: the Basic-auth token is sent
 * on the login probe, retained after a successful login, and not
 * retained when the backend rejects the credentials.
 */
class TransportTest {

    @OptIn(ExperimentalEncodingApi::class)
    private fun basicToken(username: String, password: String): String =
        "Basic " + Base64.Default.encode((username + ":" + password).encodeToByteArray())

    @Test
    fun loginProbeCarriesBasicAuthHeader() {
        val transport = RecordingTransport()

        assertTrue(transport.login("sven", "pw"))

        assertEquals(basicToken("sven", "pw"), transport.seenHeaders.single()["Authorization"])
    }

    @Test
    fun successfulLoginRetainsAuthorization() {
        val transport = RecordingTransport()

        assertTrue(transport.login("sven", "pw"))

        assertEquals(basicToken("sven", "pw"), transport.authorization)
    }

    @Test
    fun rejectedLoginDoesNotRetainAuthorization() {
        val transport = RecordingTransport()
        transport.reject = true

        assertFalse(transport.login("sven", "wrong"))

        assertNull(transport.authorization)
    }
}