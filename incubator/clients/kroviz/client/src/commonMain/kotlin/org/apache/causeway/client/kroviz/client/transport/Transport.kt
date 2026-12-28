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
import kotlinx.serialization.SerializationException
import org.apache.causeway.client.kroviz.client.JsonSupport
import org.apache.causeway.client.kroviz.to.HttpError

/**
 * Raw result of a single HTTP round trip against the backend.
 *
 * Non-2xx responses are *not* exceptions here; [httpError] offers a
 * best effort decode of the RESTful Objects error representation
 * (`{"httpStatusCode": ..., "message": ...}`) that the viewer returns.
 */
class TransportResponse(
    val statusCode: Int,
    val body: String,
    val message: String? = null
) {
    val isSuccess: Boolean
        get() = statusCode in 200..299

    fun httpError(): HttpError? {
        if (isSuccess) {
            return null
        }
        return try {
            JsonSupport.json.decodeFromString<HttpError>(body)
        } catch (e: SerializationException) {
            // e.g. Spring's default error body {"status":..., "error":...}
            null
        }
    }
}

/**
 * Minimal HTTP transport abstraction of the client layer.
 *
 * The KVision client keeps its own XMLHttpRequest based transport
 * ([org.apache.causeway.client.kroviz.core.event.RoXmlHttpRequest]);
 * implementations of this interface are supplied by the front ends
 * that consume [org.apache.causeway.client.kroviz.client.RestfulClient]
 * (the Vaadin JVM client provides one in `:vaadin`).
 *
 * [request] is synchronous on purpose: the front ends render a view
 * from a single response and block the calling (server-side) thread
 * while waiting for it.
 */
abstract class Transport {

    protected abstract fun request(
        method: String,
        url: String,
        body: String? = null,
        headers: Map<String, String> = emptyMap()
    ): TransportResponse

    fun get(url: String): TransportResponse = request("GET", url)

    fun put(url: String, body: String? = null): TransportResponse = request("PUT", url, body)

    fun post(
        url: String,
        body: String? = null,
        contentType: String = "application/json"
    ): TransportResponse = request("POST", url, body, mapOf("Content-Type" to contentType))

    /**
     * The `Authorization` header value (a Basic-auth token) retained
     * after a successful [login], or null when not logged in.
     *
     * The backend authenticates each request individually (no session
     * is established), so transport implementations are expected to
     * attach this header to all requests after the login.
     */
    var authorization: String? = null
        protected set

    /**
     * Basic-auth login against the backend's home URL.
     *
     * @return true when the backend accepts the credentials
     */
    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    open fun login(username: String, password: String): Boolean {
        val token = "Basic ${basicCredentials(username, password)}"
        val accepted = request(
            "GET", "/", null, mapOf("Authorization" to token)
        ).isSuccess
        authorization = if (accepted) token else null
        return accepted
    }

    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    private fun basicCredentials(username: String, password: String): String =
        Base64.Default.encode((username + ":" + password).encodeToByteArray())
}