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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import io.opentelemetry.proto.trace.v1.Span;

/**
 * The agent owns a single ordered batch exporter for the life of the worker.
 * Consume through the end marker, even when we expect no application spans.
 */
final class AgentSpanWindow {
    private final BlockingQueue<List<Span>> exported = new LinkedBlockingQueue<>();

    void accept(final List<Span> batch) {
        exported.add(batch);
    }

    List<Span> collect(final String id, final Duration timeout) throws InterruptedException {
        final long deadline = System.nanoTime() + timeout.toNanos();
        final var result = new ArrayList<Span>();
        Span start = null;
        while (true) {
            final var batch = exported.poll(deadline - System.nanoTime(), TimeUnit.NANOSECONDS);
            if (batch == null)
                throw new AssertionError("Timed out waiting for agent export " + id
                        + (start == null ? " start" : " end"));
            // OTLP groups each request by scope, so the end marker may precede work in the same batch.
            if (start == null) {
                start = batch.stream().filter(span -> span.getName().equals(id + "/start")).findFirst().orElse(null);
                if (start == null) continue;
            }
            boolean complete = false;
            for (var span : batch) {
                if (span == start) continue;
                if (span.getName().equals(id + "/end")) {
                    complete = true;
                } else if (span.getStartTimeUnixNano() < start.getStartTimeUnixNano()) {
                    throw new AssertionError("Late span from an earlier scenario: " + span.getName());
                } else {
                    result.add(span);
                }
            }
            if (complete) return result;
        }
    }
}
