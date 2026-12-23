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
import org.apache.causeway.client.kroviz.client.vm.ArgumentVM
import org.apache.causeway.client.kroviz.client.vm.CollectionVM
import org.apache.causeway.client.kroviz.client.vm.ObjectDecoder
import org.apache.causeway.client.kroviz.client.vm.ObjectVM
import org.apache.causeway.client.kroviz.to.Action
import org.apache.causeway.client.kroviz.to.HttpError
import org.apache.causeway.client.kroviz.to.Restful
import org.apache.causeway.client.kroviz.to.mb.Menubars

/**
 * Exception for a non-successful round trip to the backend.
 *
 * [statusCode] is the HTTP status, [httpError] the decoded
 * RESTful Objects error body (when the response was one); [message]
 * is a human readable message derived from both.
 */
class RestfulClientException(
    val statusCode: Int,
    val httpError: HttpError?,
    message: String
) : RuntimeException(message)

/**
 * Platform independent facade for the front ends to talk to the
 * Apache Causeway backend: fetches objects and collections, invokes
 * actions.  Built on a [Transport] supplied by the front end
 * (the Vaadin client provides a JVM implementation; unit tests
 * provide fixtures) and on the [ObjectDecoder] view model decoders.
 *
 * This is a *fresh, minimal* implementation for the Vaadin client;
 * the KVision client keeps its own, more mature transport in
 * `:kvision` until that code can be migrated over as well.
 */
class RestfulClient(private val transport: Transport) {

    val decoder = ObjectDecoder(fetch = { url -> transport.get(url).body })

    /** The backend's `Restful` (user/session) representation.  A 401 means: not logged in. */
    fun home(): Restful {
        val response = transport.get("/")
        checkResponse(response)
        return JsonSupport.json.decodeFromString<Restful>(response.body)
    }

    /** The menubars of the application. */
    fun menubars(): Menubars {
        val response = transport.get("/menuBars")
        checkResponse(response)
        return JsonSupport.json.decodeFromString<Menubars>(response.body)
    }

    /**
     * Basic-auth login.
     *
     * @return true when the backend accepts the credentials
     */
    fun login(username: String, password: String): Boolean =
        transport.login(username, password)

    /** Fetches and decodes a domain object at [url]. */
    fun fetchObject(url: String): ObjectVM =
        decoder.decodeObject(checkResponse(transport.get(url)).body)

    /** Fetches and decodes a collection representation at [url]. */
    fun collection(url: String): CollectionVM =
        decoder.decodeCollection(checkResponse(transport.get(url)).body)

    /** Fetches the parameters of the action description at [detailsUrl]. */
    fun actionArguments(detailsUrl: String): List<ArgumentVM> {
        val response = checkResponse(transport.get(detailsUrl))
        val action = JsonSupport.json.decodeFromString<Action>(response.body)
        return action.parameters.values
            .map { p -> ArgumentVM(name = p.name.ifEmpty { p.id }, hint = p.description) }
    }

    /**
     * Invokes [actionUrl] with the given JSON arguments (or [null]
     * for a no-argument action) and decodes the action result.
     *
     * @throws RestfulClientException for a non-2xx response (validation
     * error, disabled action, ...)
     */
    fun invoke(actionUrl: String, arguments: String? = null): ActionResultVM {
        val response = if (arguments != null) {
            transport.post(actionUrl, arguments)
        } else {
            transport.put(actionUrl)
        }
        checkResponse(response)
        return decoder.decodeActionResult(response.body)
    }

    private fun checkResponse(response: TransportResponse): TransportResponse {
        if (response.isSuccess) {
            return response
        }
        val error = response.httpError()
        val message = error?.getMessage()
            ?: response.message
            ?: "Unexpected response from the backend (HTTP ${response.statusCode})"
        throw RestfulClientException(response.statusCode, error, message)
    }
}