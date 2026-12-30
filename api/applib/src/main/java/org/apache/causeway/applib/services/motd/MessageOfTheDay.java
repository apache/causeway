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
package org.apache.causeway.applib.services.motd;

import java.io.Serializable;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import lombok.Builder;

/**
 * An application-provided message to show during a bounded period.
 *
 * <p>The {@link #title() title} is plain text, while
 * {@link #detailHtml() detailHtml} is trusted HTML that viewers render
 * without sanitizing.</p>
 *
 * @since 4.0 {@index}
 */
@Builder
public record MessageOfTheDay(
        String title,
        String detailHtml,
        Instant displayFrom,
        Duration displayDuration) implements Serializable {

    private static final long serialVersionUID = 1L;

    public MessageOfTheDay {
        title = Objects.requireNonNull(title, "title");
        detailHtml = Objects.requireNonNull(detailHtml, "detailHtml");
        displayFrom = Objects.requireNonNull(displayFrom, "displayFrom");
        displayDuration = requirePositive(displayDuration);
        deriveDisplayUntil(displayFrom, displayDuration);
    }

    /**
     * Returns the exclusive end of the display interval.
     */
    public Instant displayUntil() {
        return deriveDisplayUntil(displayFrom, displayDuration);
    }

    /**
     * Tests against the half-open interval from {@link #displayFrom()},
     * inclusive, until {@link #displayUntil()}, exclusive.
     */
    public boolean isActiveAt(final Instant instant) {
        Objects.requireNonNull(instant, "instant");
        return !instant.isBefore(displayFrom)
                && instant.isBefore(displayUntil());
    }

    private static Duration requirePositive(final Duration duration) {
        Objects.requireNonNull(duration, "displayDuration");
        if(duration.isZero() || duration.isNegative()) {
            throw new IllegalArgumentException("displayDuration must be positive");
        }
        return duration;
    }

    private static Instant deriveDisplayUntil(
            final Instant displayFrom,
            final Duration displayDuration) {
        try {
            return displayFrom.plus(displayDuration);
        } catch (DateTimeException | ArithmeticException ex) {
            throw new IllegalArgumentException(
                    "displayFrom plus displayDuration is outside the Instant range",
                    ex);
        }
    }

}
