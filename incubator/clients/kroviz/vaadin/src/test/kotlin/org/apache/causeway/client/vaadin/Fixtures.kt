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
package org.apache.causeway.client.vaadin

import org.apache.causeway.client.kroviz.client.transport.Transport
import org.apache.causeway.client.kroviz.client.transport.TransportResponse

/** A [Transport] that serves in-memory bodies keyed by request URL. */
class FixtureRestfulClient(
    private val bodies: Map<String, Pair<Int, String>>
) : Transport() {

    val requests = mutableListOf<String>()

    override fun request(
        method: String,
        url: String,
        body: String?,
        headers: Map<String, String>
    ): TransportResponse {
        requests += "$method $url"
        val entry = bodies[url] ?: return TransportResponse(404, "", "not found: $url")
        return TransportResponse(entry.first, entry.second)
    }
}

/** Shorthand for a fixture response. */
fun resp(statusCode: Int, body: String): Pair<Int, String> = statusCode to body