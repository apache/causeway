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
package org.apache.causeway.viewer.wicket.viewer.integration;

import java.lang.management.ManagementFactory;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.apache.wicket.ThreadContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.apache.causeway.applib.services.iactn.InteractionContext;
import org.apache.causeway.applib.services.iactn.InteractionService;
import org.apache.causeway.applib.services.user.UserMemento;
import org.apache.causeway.applib.services.user.UserService;
import org.apache.causeway.core.metamodel.context.MetaModelContext;

class SessionAuthenticatorConcurrencyTest extends AuthenticatedWebSessionForCauseway_TestAbstract {

    @Test
    void parallelPrimedRequestsValidateTheirOwnIdentity() throws Exception {
        setUp();
        when(mmc.getAuthenticationManager()).thenReturn(mockAuthMgr);
        when(mockAuthMgr.isSessionValid(any())).thenReturn(true);

        var primed = new CountDownLatch(1);
        var resume = new CountDownLatch(1);
        webSession = new AuthenticatedWebSessionForCauseway(mockRequest) {
            @Override public MetaModelContext getMetaModelContext() {
                return mmc;
            }

            @Override public void setPrimedInteractionContext(final InteractionContext context) {
                super.setPrimedInteractionContext(context);
                // Pause after the synchronized setter returns, before the synchronized getter.
                if ("alice".equals(context.getUser().name())) {
                    primed.countDown();
                    try {
                        assertTrue(resume.await(10, TimeUnit.SECONDS));
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new AssertionError(e);
                    }
                }
            }
        };

        var alice = request("alice");
        var bob = request("bob");
        var first = Thread.ofPlatform().start(alice);
        try {
            assertTrue(primed.await(5, TimeUnit.SECONDS));
            var second = Thread.ofPlatform().start(bob);
            // With the outer lock Bob blocks on Alice. Without it he replaces her context.
            awaitContentionOrCompletion(first, second);
        } finally {
            resume.countDown();
        }
        assertEquals("alice", alice.get(5, TimeUnit.SECONDS));
        assertEquals("bob", bob.get(5, TimeUnit.SECONDS));
    }

    private FutureTask<String> request(final String name) {
        var user = UserMemento.ofName(name).withAuthenticationSource(UserMemento.AuthenticationSource.EXTERNAL);
        var interactions = mock(InteractionService.class);
        when(interactions.currentInteractionContext())
                .thenReturn(Optional.of(InteractionContext.ofUserWithSystemDefaults(user)));
        var authenticator = new SessionAuthenticator(interactions, mock(UserService.class));
        return new FutureTask<>(() -> {
            ThreadContext.setSession(webSession);
            try {
                return authenticator.determineInteractionContext().orElseThrow().getUser().name();
            } finally {
                ThreadContext.detach();
            }
        });
    }

    private static void awaitContentionOrCompletion(final Thread first, final Thread second)
            throws InterruptedException {
        var threads = ManagementFactory.getThreadMXBean();
        var deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (second.isAlive()) {
            var info = threads.getThreadInfo(second.threadId());
            if (info != null && info.getLockOwnerId() == first.threadId()) {
                return;
            }
            assertTrue(System.nanoTime() < deadline, "Second request neither blocked on the first nor finished");
            second.join(10);
        }
    }
}
