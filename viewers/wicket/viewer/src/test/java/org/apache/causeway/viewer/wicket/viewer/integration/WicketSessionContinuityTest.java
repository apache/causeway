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

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.apache.catalina.Manager;
import org.apache.catalina.startup.Tomcat;
import org.apache.wicket.Page;
import org.apache.wicket.Session;
import org.apache.wicket.markup.html.WebPage;
import org.apache.wicket.protocol.http.WebApplication;
import org.apache.wicket.protocol.http.WicketFilter;
import org.apache.wicket.protocol.http.WicketServlet;
import org.apache.wicket.request.Request;
import org.apache.wicket.request.Response;
import org.apache.wicket.request.cycle.IRequestCycleListener;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.request.resource.ResourceReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.apache.causeway.applib.services.iactn.InteractionContext;
import org.apache.causeway.applib.services.iactn.InteractionService;
import org.apache.causeway.applib.services.session.SessionSubscriber;
import org.apache.causeway.applib.services.user.UserMemento;
import org.apache.causeway.applib.services.user.UserService;
import org.apache.causeway.commons.collections.Can;
import org.apache.causeway.core.metamodel.context.MetaModelContext;
import org.apache.causeway.core.security.authentication.manager.AuthenticationManager;

class WicketSessionContinuityTest {

    private Manager sessions;
    private final Tomcat server = new Tomcat();
    private final HttpClient client = HttpClient.newHttpClient();
    private final CountDownLatch validated = new CountDownLatch(1);
    private final CountDownLatch release = new CountDownLatch(1);
    private final MetaModelContext mmc = mock(MetaModelContext.class);
    private final AuthenticationManager manager = mock(AuthenticationManager.class);
    private final SessionSubscriber subscriber = mock(SessionSubscriber.class);
    private final InteractionService interactions = mock(InteractionService.class);
    private final SessionAuthenticator authenticator =
            new SessionAuthenticator(interactions, mock(UserService.class));

    @BeforeEach
    void start(@TempDir final Path base) throws Exception {
        when(mmc.getAuthenticationManager()).thenReturn(manager);
        when(manager.isSessionValid(any())).thenReturn(true);
        when(manager.authenticate(any())).thenReturn(InteractionContext.ofUserWithSystemDefaults(UserMemento.ofName("alice")));
        when(interactions.currentInteractionContext()).thenAnswer(invocation -> {
            var op = RequestCycle.get().getRequest().getUrl().getQueryParameterValue("op").toString();
            return switch (op) {
                case "alice", "bob" -> Optional.of(InteractionContext.ofUserWithSystemDefaults(
                        UserMemento.ofName(op).withAuthenticationSource(UserMemento.AuthenticationSource.EXTERNAL)));
                default -> Optional.empty();
            };
        });
        server.setBaseDir(base.toString());
        server.setPort(0);
        server.getConnector().setProperty("address", "127.0.0.1");
        var context = server.addContext("", base.toString());
        Tomcat.addServlet(context, "viewer", new WicketServlet() {
            @Override protected WicketFilter newWicketFilter() {
                var filter = new WicketFilter(new TestApplication());
                filter.setFilterPath("");
                return filter;
            }
        });
        context.addServletMappingDecoded("/*", "viewer");
        server.start();
        sessions = context.getManager();
    }

    @AfterEach
    void stop() throws Exception {
        release.countDown();
        client.close();
        try {
            server.stop();
        } finally {
            server.destroy();
        }
    }

    @Test
    void overlappingRequestsRetainTheAuthenticatedUser() throws Exception {
        var anonymous = request("start", null, "anonymous");
        var cookie = request("alice", anonymous, "alice");
        var held = send("hold", cookie);
        try {
            assertTrue(validated.await(10, TimeUnit.SECONDS));
            request("read", cookie, "alice");
        } finally {
            release.countDown();
        }
        check(held.get(), "alice");
        request("read", cookie, "alice");
    }

    @Test
    void rejectedContextCannotOpenAnInteraction() throws Exception {
        var cookie = request("alice", request("start", null, "anonymous"), "alice");
        when(manager.isSessionValid(any())).thenReturn(false);
        request("read", cookie, "anonymous");
    }

    @Test
    void freshExternalContextForSameUserContinuesSession() throws Exception {
        var cookie = request("alice", request("start", null, "anonymous"), "alice");
        assertEquals(cookie, request("alice", cookie, "alice"));
    }

    @Test
    void externalSignInAndPrincipalChangesRenewTheSession() throws Exception {
        var anonymous = request("start", null, "anonymous");
        var alice = request("alice", anonymous, "alice");
        assertNotEquals(anonymous, alice);
        request("read", anonymous, "anonymous");
        var bob = request("bob", alice, "bob");
        assertNotEquals(alice, bob);
        request("read", alice, "anonymous");
        request("read", bob, "bob");
    }

    @Test
    void changingAuthenticationSourceRenewsTheSessionForTheSameName() throws Exception {
        var local = request("credentials", request("start", null, "anonymous"), "alice");
        var external = request("alice", local, "alice");
        assertNotEquals(local, external);
        request("read", local, "anonymous");
        request("read", external, "alice");
    }

    @Test
    void credentialsRenewTheSessionEvenForTheSameUser() throws Exception {
        var anonymous = request("start", null, "anonymous");
        var first = request("credentials", anonymous, "alice");
        assertNotEquals(anonymous, first);
        request("read", anonymous, "anonymous");
        var second = request("credentials", first, "alice");
        assertNotEquals(first, second);
        request("read", first, "anonymous");
        request("read", second, "alice");
    }

    @Test
    void logoutEndsTheSessionAndLogsTheUser() throws Exception {
        var cookie = request("credentials", request("start", null, "anonymous"), "alice");
        request("logout", cookie, "alice");
        request("read", cookie, "anonymous");
        var guid = ArgumentCaptor.forClass(UUID.class);
        verify(subscriber).log(eq(SessionSubscriber.Type.LOGIN), eq("alice"), any(), isNull(), guid.capture(), any());
        verify(subscriber).log(eq(SessionSubscriber.Type.LOGOUT), eq("alice"), any(),
                eq(SessionSubscriber.CausedBy.USER), eq(guid.getValue()), any());
    }

    @Test
    void containerExpiryLogsTheUserOutsideARequest() throws Exception {
        var cookie = request("credentials", request("start", null, "anonymous"), "alice");
        sessions.findSession(cookie.split("=", 2)[1]).expire();
        request("read", cookie, "anonymous");
        verify(subscriber).log(eq(SessionSubscriber.Type.LOGOUT), eq("alice"), any(),
                eq(SessionSubscriber.CausedBy.SESSION_EXPIRATION), any(), any());
    }

    private CompletableFuture<HttpResponse<String>> send(final String op, final String cookie) {
        var url = "http://127.0.0.1:" + server.getConnector().getLocalPort() + "/probe?op=" + op;
        var builder = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15));
        if (cookie != null) {
            builder.header("Cookie", cookie);
        }
        return client.sendAsync(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String request(final String op, final String cookie, final String expected) throws Exception {
        var response = send(op, cookie).get();
        check(response, expected);
        return response.headers().firstValue("Set-Cookie")
                .map(header -> header.split(";", 2)[0]).orElse(cookie);
    }

    private void check(final HttpResponse<String> response, final String expected) {
        assertEquals(200, response.statusCode());
        assertEquals(expected, response.body());
    }

    private class TestApplication extends WebApplication {
        @Override public Class<? extends Page> getHomePage() {
            return WebPage.class;
        }

        @Override public Session newSession(final Request request, final Response response) {
            return new AuthenticatedWebSessionForCauseway(request) {
                @Override protected Can<SessionSubscriber> getSessionLoggingServices() {
                    return Can.of(subscriber);
                }

                @Override public MetaModelContext getMetaModelContext() {
                    return mmc;
                }
            };
        }

        @Override protected void init() {
            super.init();
            getRequestCycleListeners().add(new IRequestCycleListener() {
                @Override public void onBeginRequest(final RequestCycle cycle) {
                    var session = AuthenticatedWebSessionForCauseway.get();
                    var op = cycle.getRequest().getUrl().getQueryParameterValue("op").toString();
                    if ("start".equals(op)) {
                        session.bind();
                    } else if ("credentials".equals(op)) {
                        session.signIn("alice", "test");
                    }
                    var user = authenticator.determineInteractionContext()
                            .map(ic -> ic.getUser().name()).orElse("anonymous");
                    var request = (jakarta.servlet.http.HttpServletRequest) cycle.getRequest().getContainerRequest();
                    request.setAttribute("user", user);
                    if ("logout".equals(op)) {
                        session.signOut();
                    }
                }
            });
            mountResource("/probe", ResourceReference.of("probe", () -> attributes -> {
                var request = (jakarta.servlet.http.HttpServletRequest) attributes.getRequest().getContainerRequest();
                if ("hold".equals(request.getParameter("op"))) {
                    validated.countDown();
                    try {
                        if (!release.await(20, TimeUnit.SECONDS)) {
                            throw new IllegalStateException("Timed out waiting for parallel request");
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException(e);
                    }
                }
                attributes.getResponse().write((String) request.getAttribute("user"));
            }));
        }
    }
}
