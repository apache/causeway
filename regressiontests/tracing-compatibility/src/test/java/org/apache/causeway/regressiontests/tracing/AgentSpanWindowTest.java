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
package org.apache.causeway.regressiontests.tracing;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.opentelemetry.proto.trace.v1.Span;

class AgentSpanWindowTest {
    private final AgentSpanWindow window = new AgentSpanWindow();

    @Test
    void separatesBatchesWithoutHidingDuplicates() throws Exception {
        var work = span("work", 2);
        window.accept(List.of(span("a/start", 1)));
        window.accept(List.of(span("a/end", 3), work, work));
        window.accept(List.of(span("b/start", 4), span("b/end", 5)));

        assertEquals(List.of(work, work), window.collect("a", Duration.ofSeconds(1)));
        assertEquals(List.of(), window.collect("b", Duration.ofSeconds(1)));
    }

    @Test
    void rejectsLateSpans() {
        window.accept(List.of(span("b/start", 2)));
        window.accept(List.of(span("late", 1)));
        window.accept(List.of(span("b/end", 3)));

        var failure = assertThrows(AssertionError.class, () -> window.collect("b", Duration.ofSeconds(1)));
        assertEquals("Late span from an earlier scenario: late", failure.getMessage());
    }

    @Test
    void missingEndMarkerCannotPassAnAbsenceCheck() {
        window.accept(List.of(span("a/start", 1)));

        var failure = assertThrows(AssertionError.class, () -> window.collect("a", Duration.ofMillis(10)));
        assertEquals("Timed out waiting for agent export a end", failure.getMessage());
    }

    private static Span span(final String name, final long start) {
        return Span.newBuilder().setName(name).setStartTimeUnixNano(start).build();
    }
}
