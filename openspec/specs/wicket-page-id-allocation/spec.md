# Wicket Page Id Allocation Specification

## Purpose

Define how the Wicket viewer allocates page ids, so that URLs built from page ids (download links, Ajax callbacks, page render URLs) are not reused across a browser's successive sessions, and a stale URL from an earlier session cannot resolve to a page of a later one.

## Requirements

### Requirement: Page ids start from the session's creation time
The Wicket viewer SHALL start each session's page id counter at the number of whole seconds elapsed between 2020-01-01T00:00:00Z and the moment the session is created. Each page id the session allocates after that SHALL be one greater than the previous one.

#### Scenario: First page id of a new session
- **WHEN** a session is created at 2026-11-30T15:00:00Z
- **THEN** the first page id it allocates is 218,214,000 (the seconds between 2020-01-01T00:00:00Z and 2026-11-30T15:00:00Z)

#### Scenario: Subsequent page ids are consecutive
- **WHEN** a session whose first page id is N allocates two more page ids
- **THEN** those page ids are N+1 and N+2

#### Scenario: Allocating a page id marks the session dirty
- **WHEN** the session allocates a page id
- **THEN** the session is marked dirty, as Wicket's own `Session.nextPageId()` does

### Requirement: A later session does not reuse an earlier session's page ids
For two sessions of the same browser, if the earlier session allocated fewer page ids than the number of seconds between the two sessions' creation, then every page id allocated by the later session SHALL be greater than every page id allocated by the earlier one.

#### Scenario: Re-signing in after a session ends
- **WHEN** session A is created at T1 and allocates 50 page ids, and session B is created at T1 + 2 hours
- **THEN** session B's first page id is greater than the last page id allocated by session A

#### Scenario: A stale page URL from an earlier session
- **WHEN** a request in session B carries a page id that was allocated by the earlier session A (for example a download link, an Ajax callback or a `?n` render URL from a tab left open)
- **THEN** the viewer does not resolve it to any page instance of session B

### Requirement: Page ids stay within the non-negative int range by cycling back to 0
The seed SHALL be the elapsed seconds since 2020-01-01T00:00:00Z modulo 2^31, so it is always a non-negative `int` and cycles back to 0 instead of overflowing (first in January 2088). The page id that follows `Integer.MAX_VALUE` in a session SHALL be 0. Page ids SHALL never be negative.

#### Scenario: Seed on the base date
- **WHEN** the seed is computed at exactly 2020-01-01T00:00:00Z
- **THEN** the seed is 0

#### Scenario: Seed at the end of the int range
- **WHEN** the seed is computed exactly 2,147,483,647 seconds after 2020-01-01T00:00:00Z
- **THEN** the seed is 2,147,483,647

#### Scenario: Seed cycles back to 0
- **WHEN** the seed is computed exactly 2,147,483,648 seconds after 2020-01-01T00:00:00Z
- **THEN** the seed is 0
- **AND** at 2,147,483,658 seconds after the base date, the seed is 10

#### Scenario: Counter cycles back to 0
- **WHEN** a session's last allocated page id is 2,147,483,647 (`Integer.MAX_VALUE`)
- **THEN** the next page id it allocates is 0

