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

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/** One serial command stream per fixture JVM. A failed process is never reused. */
final class FixtureProcess implements AutoCloseable {
    private static final String OK = "CAUSEWAY_TRACING_FIXTURE_OK";
    private static final long TIMEOUT = Long.getLong("causeway.tracing.timeout-seconds", 180L);

    private final Process process;
    private final BufferedWriter commands;
    private final Path output;
    private final LinkedBlockingQueue<String> events = new LinkedBlockingQueue<>();
    private final Thread reader;

    FixtureProcess(final ProcessBuilder builder, final String mode) throws IOException {
        output = Files.createTempFile(Path.of("target"), "fixture-" + mode + "-", ".log");
        process = builder.redirectErrorStream(true).start();
        commands = process.outputWriter(StandardCharsets.UTF_8);
        reader = Thread.ofPlatform().daemon().start(this::readOutput);
        System.out.printf("[tracing] worker mode=%s pid=%d log=%s%n", mode, process.pid(), output);
    }

    private void readOutput() {
        try (var input = process.inputReader(StandardCharsets.UTF_8);
                var log = Files.newBufferedWriter(output)) {
            for (String line; (line = input.readLine()) != null; ) {
                log.write(line);
                log.newLine();
                log.flush();
                if (line.equals(TracingWorker.READY) || line.equals(OK) || line.startsWith(TracingWorker.DONE))
                    events.add(line);
            }
        } catch (IOException ex) {
            events.add(ex.toString());
        } finally {
            events.add("worker output closed");
        }
    }

    void awaitStartup() throws InterruptedException {
        expect(TracingWorker.READY, "startup", System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT));
    }

    String run(final Class<?> fixture, final List<String> arguments) throws IOException, InterruptedException {
        String id = UUID.randomUUID().toString();
        commands.write(id + "\t" + fixture.getSimpleName() + "\t" + String.join("\t", arguments));
        commands.newLine();
        commands.flush();
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT);
        expect(OK, "fixture execution", deadline);
        expect(TracingWorker.DONE + id, "context shutdown", deadline);
        return id;
    }

    private void expect(final String expected, final String stage, final long deadline) throws InterruptedException {
        String actual = events.poll(deadline - System.nanoTime(), TimeUnit.NANOSECONDS);
        if (!expected.equals(actual))
            throw new AssertionError(stage + ": " + (actual == null ? "timed out after " + TIMEOUT + "s" : actual));
    }

    String diagnostics() {
        try {
            var log = Files.readString(output);
            return output + "\n" + log.substring(Math.max(0, log.length() - 4000));
        } catch (IOException ex) {
            return output + ": " + ex;
        }
    }

    void abort() throws InterruptedException {
        process.destroyForcibly();
        if (!process.waitFor(10, TimeUnit.SECONDS))
            throw new AssertionError("Cannot terminate worker " + process.pid());
    }

    @Override
    public void close() throws Exception {
        try {
            commands.close();
            if (!process.waitFor(30, TimeUnit.SECONDS))
                throw new AssertionError("Worker shutdown timed out: " + diagnostics());
            reader.join(5000);
            if (process.exitValue() != 0)
                throw new AssertionError("Worker exit " + process.exitValue() + ": " + diagnostics());
        } finally {
            if (process.isAlive()) abort();
        }
    }
}
