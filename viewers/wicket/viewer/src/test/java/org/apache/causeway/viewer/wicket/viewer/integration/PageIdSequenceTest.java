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

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PageIdSequenceTest {

    private static Instant base(final long plusSeconds) {
        return PageIdSequence.BASE.plusSeconds(plusSeconds);
    }

    @Test
    void seedOnTheBaseDateIsZero() {
        assertEquals(0, PageIdSequence.seedAt(Instant.parse("2020-01-01T00:00:00Z")));
    }

    @Test
    void seedIsTheSecondsSinceTheBaseDate() {
        assertEquals(218_214_000, PageIdSequence.seedAt(Instant.parse("2026-11-30T15:00:00Z")));
    }

    @Test
    void seedAtTheEndOfTheIntRange() {
        assertEquals(Integer.MAX_VALUE, PageIdSequence.seedAt(base(2_147_483_647L)));
    }

    @Test
    void seedCyclesBackToZero() {
        assertEquals(0, PageIdSequence.seedAt(base(2_147_483_648L)));
        assertEquals(10, PageIdSequence.seedAt(base(2_147_483_658L)));
    }

    @Test
    void startingAtUsesTheClock() {
        final Clock clock = Clock.fixed(Instant.parse("2026-11-30T15:00:00Z"), ZoneOffset.UTC);
        assertEquals(218_214_000, PageIdSequence.startingAt(clock).next());
    }

    @Test
    void idsAreConsecutive() {
        final PageIdSequence sequence = new PageIdSequence(1_000);
        assertEquals(1_000, sequence.next());
        assertEquals(1_001, sequence.next());
        assertEquals(1_002, sequence.next());
    }

    @Test
    void counterCyclesBackToZeroAfterMaxValue() {
        final PageIdSequence sequence = new PageIdSequence(Integer.MAX_VALUE);
        assertEquals(Integer.MAX_VALUE, sequence.next());
        assertEquals(0, sequence.next());
        assertEquals(1, sequence.next());
    }

    @Test
    void negativeSeedIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new PageIdSequence(-1));
    }

}
