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

import com.vaadin.flow.server.VaadinSession
import org.apache.causeway.client.kroviz.client.RestfulClient
import org.apache.causeway.client.kroviz.client.transport.Transport
import org.apache.causeway.client.kroviz.client.transport.TransportResponse
import org.apache.causeway.client.vaadin.FixtureRestfulClient
import org.apache.causeway.client.vaadin.resp
import org.apache.causeway.client.kroviz.snapshots.demo2_0_0.MENUBARS
import org.apache.causeway.client.kroviz.snapshots.demo2_0_0.RESTFUL
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.`when`
import kotlin.test.Test
import kotlin.test.assertTrue

class BootstrapLayoutTest {

    /**
     * Runs [block] with the current [VaadinSession] mocked; the mocked
     * session is returned so the test can seed the [RestfulClient]
     * attribute of the views.
     */
    private fun withSession(block: (VaadinSession) -> Unit) {
        val session = mock(VaadinSession::class.java)
        val statics = mockStatic(VaadinSession::class.java)
        try {
            statics.`when`<VaadinSession> { VaadinSession.getCurrent() }.thenReturn(session)
            block(session)
        } finally {
            statics.close()
        }
    }

    @Test
    fun rendersApplicationWhenAuthenticated() {
        withSession { session ->
            val transport = FixtureRestfulClient(
                mapOf(
                    "/" to resp(200, RESTFUL.str),
                    "/menuBars" to resp(200, MENUBARS.str)
                )
            )
            `when`(session.getAttribute(BootstrapLayout.CLIENT_ATTR))
                .thenReturn(RestfulClient(transport))

            val tree = BootstrapLayout().toStringTree()

            // navbar
            assertTrue(tree.contains("Kroviz"))
            assertTrue(tree.contains("sven"))
            // drawer: a button per service action of the menubars
            assertTrue(tree.contains("vaadin-button"))
            // welcome card
            assertTrue(tree.contains("Apache Causeway"))
        }
    }

    @Test
    fun showsLoginFormWhenNotAuthenticated() {
        withSession { session ->
            val transport = FixtureRestfulClient(
                mapOf(
                    "/" to resp(401, """{"message":"Not authenticated"}""")
                )
            )
            `when`(session.getAttribute(BootstrapLayout.CLIENT_ATTR))
                .thenReturn(RestfulClient(transport))

            val tree = BootstrapLayout().toStringTree()

            assertTrue(tree.contains("Log in"))
            assertTrue(tree.contains("vaadin-password-field"))
        }
    }

    @Test
    fun showsErrorCardWhenBackendUnreachable() {
        withSession { session ->
            val transport = object : Transport() {
                override fun request(
                    method: String,
                    url: String,
                    body: String?,
                    headers: Map<String, String>
                ): TransportResponse =
                    throw RuntimeException("could not reach the backend at http://localhost:8080/restful//")
            }
            `when`(session.getAttribute(BootstrapLayout.CLIENT_ATTR))
                .thenReturn(RestfulClient(transport))

            val tree = BootstrapLayout().toStringTree()

            assertTrue(tree.contains("Cannot reach the Causeway backend"))
            assertTrue(!tree.contains("vaadin-password-field"))
        }
    }
}