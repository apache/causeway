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

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import io.opentelemetry.api.GlobalOpenTelemetry;

/** Only the parent test writes to stdin. Each command runs a fresh Spring context. */
public final class TracingWorker {
    static final String READY = "CAUSEWAY_WORKER_READY";
    static final String DONE = "CAUSEWAY_WORKER_DONE ";

    public static void main(final String[] args) throws Exception {
        boolean agent = Boolean.parseBoolean(args[0]);
        var input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        System.out.println(READY);
        for (String line; (line = input.readLine()) != null; ) {
            var fields = line.split("\\t");
            var id = fields[0];
            var properties = Arrays.copyOfRange(fields, 2, fields.length);
            if (agent) mark(id + "/start");
            switch (fields[1]) {
                case "MicrometerTracingAgentFixture" -> MicrometerTracingAgentFixture.main(properties);
                case "SemanticTraceTracingFixture" -> SemanticTraceTracingFixture.main(properties);
                case "EntryPointTracingFixture" -> EntryPointTracingFixture.main(properties);
                default -> throw new IllegalArgumentException(fields[1]);
            }
            if (agent) mark(id + "/end");
            System.out.println(DONE + id);
        }
    }

    private static void mark(final String name) {
        GlobalOpenTelemetry.getTracer("causeway.fixture").spanBuilder(name).setNoParent().startSpan().end();
    }
}
