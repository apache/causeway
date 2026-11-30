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

import java.io.Serializable;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Allocates the Wicket page ids of one session, starting from the session's creation time
 * rather than from 0.
 * <p>
 * Wicket's own counter starts every session at 0, so URLs built from page ids
 * (eg download links {@code wicket/page?<pageId>--<path>-download}) are reused for different
 * objects across a browser's successive sessions, and a browser may answer them from its cache.
 * Seeding with the seconds elapsed since {@link #BASE} gives each later session of the same
 * browser a range of ids that does not overlap an earlier session's (unless the earlier one
 * allocated more than one page id per second for its whole life).
 * <p>
 * Both the seed and the counter cycle back to 0 at the end of the non-negative {@code int}
 * range (first in January 2088), so page ids are never negative.
 */
final class PageIdSequence implements Serializable {

    private static final long serialVersionUID = 1L;

    static final Instant BASE = Instant.parse("2020-01-01T00:00:00Z");

    /** 2^31: the number of non-negative {@code int} values. */
    private static final long RANGE = 1L << 31;

    private final AtomicInteger nextId;

    PageIdSequence(final int seed) {
        if (seed < 0) {
            throw new IllegalArgumentException("seed must not be negative: " + seed);
        }
        this.nextId = new AtomicInteger(seed);
    }

    static PageIdSequence startingAt(final Clock clock) {
        return new PageIdSequence(seedAt(clock.instant()));
    }

    /**
     * The seconds elapsed between {@link #BASE} and the given instant, modulo 2^31.
     */
    static int seedAt(final Instant instant) {
        final long seconds = Duration.between(BASE, instant).getSeconds();
        return (int) Math.floorMod(seconds, RANGE);
    }

    /**
     * The next page id; the id following {@link Integer#MAX_VALUE} is 0.
     */
    int next() {
        return nextId.getAndUpdate(id -> id == Integer.MAX_VALUE ? 0 : id + 1);
    }

}
