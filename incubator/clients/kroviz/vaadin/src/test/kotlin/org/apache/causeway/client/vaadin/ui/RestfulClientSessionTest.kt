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
import org.apache.causeway.client.vaadin.FixtureRestfulClient
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.eq
import org.mockito.Mockito.doAnswer
import org.mockito.Mockito.mock
import org.mockito.Mockito.mockStatic
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import kotlin.test.Test
import kotlin.test.assertSame

class RestfulClientSessionTest {

    /** Runs [block] with the current [VaadinSession] mocked; the mocked session is returned. */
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
    fun returnsTheClientStoredInTheSession() {
        withSession { session ->
            val client = RestfulClient(FixtureRestfulClient(emptyMap()))
            `when`(session.getAttribute(BootstrapLayout.CLIENT_ATTR)).thenReturn(client)

            assertSame(client, RestfulClientSession.current())

            verify(session, never()).setAttribute(eq(BootstrapLayout.CLIENT_ATTR), any())
        }
    }

    @Test
    fun seedsTheSessionOnFirstAccess() {
        withSession { session ->
            var stored: RestfulClient? = null
            `when`(session.getAttribute(BootstrapLayout.CLIENT_ATTR)).thenAnswer { stored }
            doAnswer { invocation ->
                stored = invocation.getArgument(1)
                null
            }.`when`(session).setAttribute(eq(BootstrapLayout.CLIENT_ATTR), any())

            val first = RestfulClientSession.current()
            assertSame(first, stored)

            // a second access returns the stored client
            assertSame(first, RestfulClientSession.current())
        }
    }
}