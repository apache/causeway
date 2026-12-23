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

package org.apache.causeway.viewer.wicket.viewer.test;

import java.util.concurrent.Callable;

import jakarta.inject.Inject;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.MethodOrderer;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Propagation;

import org.apache.causeway.applib.services.bookmark.BookmarkService;
import org.apache.causeway.applib.services.iactn.InteractionService;
import org.apache.causeway.applib.services.xactn.TransactionService;
import org.apache.causeway.commons.functional.ThrowingRunnable;
import org.apache.causeway.core.metamodel.context.MetaModelContext;
import org.apache.causeway.viewer.wicket.viewer.test.domain.dom.ArchiveRepository;
import org.apache.causeway.viewer.wicket.viewer.test.harness.DomainObjectPageTester;

/**
 * Base class for the Wicket viewer end-to-end tests.
 *
 * <p>
 *     Boots the Wicket viewer over an in-memory H2 database (see
 *     {@link CausewayViewerWicketE2ETestManifest}), and drives the page stack
 *     in-process via {@link DomainObjectPageTester}.  The fixtures are created
 *     and removed per test, in the manner of the RestfulObjects and GraphQL
 *     viewer e2e suites.
 * </p>
 */
@SpringBootTest(
        classes = {
                CausewayViewerWicketE2ETestManifest.class,
        })
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public abstract class Abstract_IntegTest {

    @Inject protected TransactionService transactionService;
    @Inject protected InteractionService interactionService;
    @Inject protected BookmarkService bookmarkService;
    @Inject protected ArchiveRepository archiveRepository;
    @Inject protected MetaModelContext metaModelContext;

    protected DomainObjectPageTester wktTester;

    @BeforeAll
    void createTester() {
        wktTester = new DomainObjectPageTester(metaModelContext);
    }

    @AfterAll
    void destroyTester() {
        if(wktTester!=null) {
            wktTester.destroy();
            wktTester = null;
        }
    }

    /**
     * Runs the given block in the manner that a production Wicket request runs:
     * within an anonymous interaction and a new transaction.
     * In the manner of the {@code regressiontests} harness
     * ({@code RegressionTestAbstract.run}).
     */
    protected void run(final ThrowingRunnable runnable) {
        interactionService.runAnonymous(() ->
            transactionService.runTransactional(Propagation.REQUIRES_NEW, runnable).ifFailureFail()
        );
    }

    /**
     * Calls the given block in the manner of
     * {@code RegressionTestAbstract.call}.
     */
    protected <T> T call(final Callable<T> callable) {
        return interactionService.callAnonymous(() ->
                transactionService.callTransactional(Propagation.REQUIRES_NEW, callable))
            .valueAsNonNullElseFail();
    }

    @BeforeEach
    void beforeEach() {
        transactionService.runTransactional(Propagation.REQUIRED, () -> {
            // no fixtures by default; subclasses create what they need
        });
    }

    @AfterEach
    void afterEach() {
        transactionService.runTransactional(Propagation.REQUIRED, () -> {
            archiveRepository.removeAll();
        });
    }

}
