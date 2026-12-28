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

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import org.apache.causeway.client.kroviz.client.RestfulClient
import org.apache.causeway.client.kroviz.client.transport.Transport
import org.apache.causeway.client.kroviz.client.transport.TransportResponse

/**
 * JVM [Transport] for the shared [org.apache.causeway.client.kroviz.client.RestfulClient],
 * implemented with [java.net.http.HttpClient].
 *
 * After a successful [login][Transport.login], the Basic-auth token is
 * retained and attached to all subsequent requests, since the backend
 * authenticates each request individually.
 *
 * @param baseUrl absolute URL of the backend, e.g. `http://localhost:8080/restful`
 * @param maxRetries number of retries on `java.net.ConnectException` (the
 * backend may boot up a little after the UI)
 */
class RestfulClientVaadin(
    private val baseUrl: String,
    private val maxRetries: Int = 3,
    httpClient: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(5))
        .followRedirects(HttpClient.Redirect.NORMAL)
        .build()
) : Transport() {

    private val client: HttpClient = httpClient

    override fun request(
        method: String,
        url: String,
        body: String?,
        headers: Map<String, String>
    ): TransportResponse {
        val absoluteUrl = if (url.startsWith("http://") || url.startsWith("https://")) url
            else "$baseUrl/${url.trimStart('/')}"
        val builder = HttpRequest.newBuilder()
            .uri(URI.create(absoluteUrl))
            .header("Accept", "application/json")
            .timeout(Duration.ofSeconds(30))
        headers.forEach { (name, value) -> builder.header(name, value) }
        if (headers.keys.none { it.equals(AUTHORIZATION_HEADER, ignoreCase = true) }) {
            authorization?.let { builder.header(AUTHORIZATION_HEADER, it) }
        }

        val methodAndBody: HttpRequest.Builder = when {
            method == "GET" -> builder.GET()
            method == "PUT" -> builder.PUT(bodyPublisher(body))
            method == "POST" -> builder.POST(bodyPublisher(body))
            else -> throw IllegalArgumentException("unsupported HTTP method: $method")
        }

        var lastError: Throwable? = null
        for (attempt in 0..maxRetries) {
            try {
                val response = client.send(methodAndBody.build(), HttpResponse.BodyHandlers.ofString())
                return TransportResponse(
                    statusCode = response.statusCode(),
                    body = response.body(),
                    message = response.headers().firstValue("X-Application-Message").orElse(null)
                )
            } catch (e: java.net.ConnectException) {
                // backend not (yet) up - retry
                lastError = e
                Thread.sleep(1_000L * (attempt + 1))
            }
        }
        throw RuntimeException("could not reach the backend at $absoluteUrl", lastError)
    }

    private fun bodyPublisher(body: String?): HttpRequest.BodyPublisher {
        val b = body ?: ""
        return if (b.isEmpty()) {
            HttpRequest.BodyPublishers.noBody()
        } else {
            HttpRequest.BodyPublishers.ofString(b)
        }
    }

    companion object {
        private const val AUTHORIZATION_HEADER = "Authorization"

        /** The backend the Vaadin client talks to, overridable via environment. */
        const val CAUSEWAY_BASE_URL = "CAUSEWAY_BASE_URL"
        const val DEFAULT_BASE_URL = "http://localhost:8080/restful"

        /** The base URL from the [CAUSEWAY_BASE_URL] environment variable, or the default. */
        fun baseUrlFromEnvironment(): String =
            System.getenv(CAUSEWAY_BASE_URL) ?: DEFAULT_BASE_URL

        /** A new [RestfulClient] talking to the backend configured in the environment. */
        fun newClient(): RestfulClient = RestfulClient(RestfulClientVaadin(baseUrlFromEnvironment()))
    }
}