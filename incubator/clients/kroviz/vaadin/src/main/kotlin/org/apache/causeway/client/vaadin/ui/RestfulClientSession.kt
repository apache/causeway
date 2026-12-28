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
package org.apache.causeway.client.vaadin.ui

import com.vaadin.flow.server.VaadinSession
import org.apache.causeway.client.kroviz.client.RestfulClient
import org.apache.causeway.client.vaadin.client.RestfulClientVaadin

/**
 * Provides the per-session [RestfulClient] of the current [VaadinSession].
 *
 * On first access a new client is created (see [RestfulClientVaadin.newClient])
 * and stored as a [VaadinSession] attribute under
 * [BootstrapLayout.CLIENT_ATTR], so that every view of the same browser
 * session shares one client.
 */
internal object RestfulClientSession {

    /** The [RestfulClient] stored in the current [VaadinSession], seeding it if necessary. */
    fun current(): RestfulClient {
        val session = VaadinSession.getCurrent()
            ?: throw IllegalStateException("No VaadinSession in scope")
        (session.getAttribute(BootstrapLayout.CLIENT_ATTR) as? RestfulClient)?.let { return it }
        val client = RestfulClientVaadin.newClient()
        session.setAttribute(BootstrapLayout.CLIENT_ATTR, client)
        return client
    }
}