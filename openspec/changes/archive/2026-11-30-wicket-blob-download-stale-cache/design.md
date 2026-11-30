## Context

Blob and clob properties are rendered with a download link (`Wkt.downloadLinkNoCache` → `ResourceLinkVolatile`). The PDF.js viewer (`PdfJsViewerPanel`) adds the same kind of link to its toolbar and to its compact (table) frame. The link is a listener on the stateful page. In the observed Estatio flow (an `EntityPage` reached by a redirect to `/wicket/entity/<oid>`), Wicket's `PageInstanceMapper` encodes the link as:

```
/wicket/wicket/page?8--theme-entityPageContainer-…-property-regularFrame-download
                    │ └┬┘
                    │  └─ no render count
                    └──── page id: a per-session counter starting at 0 (Session.pageId)
```

When the link is clicked, `ResourceLinkVolatile.onRequest()` calls `respond()` on the `ByteArrayResource` built when the panel rendered. `ByteArrayResource` leaves the cache duration at `AbstractResource`'s default (`WebResponse.MAX_CACHE_DURATION`), so the response carries:

```
Cache-Control: private, max-age=31536000
Expires:       <now + 1 year>
Pragma:        cache
```

`ResourceLinkVolatile` does add `antiCache=<uuid>` to its URL to defeat caching. But `PageInstanceMapper.mapHandler` (Wicket 9.17.0) builds the URL from the page id and component info only, so the parameter never appears in the URL.

The result, reproduced against Estatio at `5754060c` with Chrome via Playwright:

| Step | Session | Page id | Page shows | Download delivers |
|---|---|---|---|---|
| 1 | S1 | 8 | AT-18491 | AT-18491 (and is cached for a year) |
| 2 | S2 (signed in again, same browser) | 8 | AT-18490 | **AT-18491**, from the browser cache, without asking the server |

By contrast, the PDF.js inline document URL is `…property&md5=<hash of the PDF>`, served by `asBlobResourceNoCache` with `Cache-Control: no-cache, no-store`. It was correct in every run.

A second weakness was found by code reading. `PageProvider.resolve()` accepts a stored page when the page class matches (none is given for `wicket/page?n` URLs) and the render count matches (none is given here). So a stale page-id URL replayed in a newer session that has a page with that id is resolved to *that* page. Since CAUSEWAY-4078, stale URLs are replayed after transparent sign-in, which makes such replays more likely.

Constraints: Causeway 2.x is in maintenance and being decommissioned. Prefer minimal-risk, targeted fixes (`AGENTS.md`). Wicket is 9.17.0. `Session.nextPageId()` is public and non-final; `Session.dirty(boolean)` is `public final`.

## Goals / Non-Goals

**Goals:**
- A download link never delivers a different object's content than the page it is clicked on, whether the response comes from the browser cache or the server.
- This also holds for browsers whose caches already contain year-long entries from before the fix.
- A stale page-id URL from an earlier session cannot resolve to a page in a later session of the same browser.

**Non-Goals:**
- Checking on the server that the resolved page's object matches the object in the URL (a custom `IRequestMapper` or `PageProvider` comparing `objectOid` with the page's bookmark). It would be a more general guard, but it is more invasive. It is a possible follow-up.
- Serving blobs from object-addressed URLs (eg `/blob/<oid>/<property>?md5=…`) instead of page listeners. That would also stop storing blob bytes inside page instances (page-store bloat). It is a larger redesign, so it is a possible follow-up.
- Fixing or removing the ineffective `antiCache` parameter in `ResourceLinkVolatile` (see D3).
- Application-side concerns (eg Estatio's MinIO timeouts, or repeated blob fetches in `hideXxx()` methods).

## Decisions

### D1: Seed the page id counter with seconds since 2020-01-01 (chosen)

`AuthenticatedWebSessionForCauseway` overrides `nextPageId()`. It keeps its own `AtomicInteger`, seeded once when the session is constructed, and calls `dirty(false)` before taking the next id, as Wicket's implementation does. Wicket's private counter is then unused.

The seed is computed by a small pure helper. It wraps around to 0 instead of overflowing:

```
seed = secondsBetween(2020-01-01T00:00:00Z, clock.instant())  mod 2^31
     = 218,214,000 at 2026-11-30T15:00:00Z
     → reaches Integer.MAX_VALUE in January 2088, then cycles back to 0
```

The counter wraps the same way: the id after `Integer.MAX_VALUE` is 0, using `getAndUpdate(i -> i == Integer.MAX_VALUE ? 0 : i + 1)`, never negative. Wicket parses page ids as non-negative `int`s, so a plain `getAndIncrement()` going negative would break URLs.

Why this separates sessions: session A, created at T1, allocates ids `[T1, T1 + nA)`. Session B in the same browser, created later at T2, allocates ids from T2 upwards. The ranges are disjoint whenever `nA < T2 − T1`, that is, unless session A allocated more than one page id per second for its whole life. Interactive users don't. So stale URLs from earlier sessions (downloads, Ajax callbacks, `?n` render URLs, PDF.js document URLs) never match a page id in the current session. A render URL then falls back to a freshly built bookmarkable page. A listener URL fails as page-expired instead of serving another object's data.

This is also the only part of the fix that helps browsers with **existing** poisoned cache entries. Those entries are keyed by small-id URLs such as `page?8--…-download`, which new sessions never request again.

Alternatives considered:
- *Random seed*: also gives cross-session uniqueness, but only with high probability, and loses ordering. A timestamp seed separates sessions for certain under a realistic rate assumption, and the id tells you when the session started, which helps debugging.
- *Milliseconds*: wraps the `int` range every ~24 days, so the wrap-around case would be routine rather than once in 68 years.
- *Seconds since the Unix epoch*: wraps in 2038. A recent base date gives ~68 years between wraps.
- *Failing fast on overflow* (`Math.toIntExact`): would make every new session fail in 2088. Wrapping to 0 keeps the viewer working, and only briefly weakens the separation guarantee at the wrap (see Risks).
- *Setting Wicket's private `Session.pageId` by reflection*: brittle. Overriding the public `nextPageId()` is the supported route.

### D2: Serve blob and clob downloads with caching disabled (chosen)

Add a shared factory in `Wkt`, eg `byteArrayResourceNoCache(mimeType, bytes, filename)`. It returns a `ByteArrayResource` whose `configureResponse(...)` calls `super` and then `response.disableCaching()`, which is the pattern already used by `PdfJsViewerPanel.asBlobResourceNoCache`. Use it in:

- `CausewayBlobPanel.newResource`
- `CausewayClobPanel.newResource`
- `PdfJsViewerPanel.asBlobResource` (regular and compact frame download links). `asBlobResourceNoCache` can be expressed with it too.

`Content-Type` and `Content-Disposition` (attachment, with the blob's file name) stay the same.

D1 alone stops wrong downloads from new sessions. D2 closes what is left: same-session cases (eg a page id reused after a clock step backwards) and year-long storage of financial documents in browser caches. It also makes the "NoCache" in `downloadLinkNoCache` true.

Alternatives considered:
- *Force no-cache inside `ResourceLinkVolatile` for any `IResource`* (by decorating the `WebResponse` so the resource's `enableCaching` is ignored). It is more generic, but subtler: it fights the resource's own header logic. All in-tree callers pass `ByteArrayResource`s, so the factory is simpler.
- *Repair the URL uniqueness instead* (append `antiCache` to the URL string by hand). It avoids stale hits but still stores every download for a year, and does nothing for already-cached small-id URLs.

### D3: Document, don't change, `ResourceLinkVolatile`'s `antiCache` parameter (chosen)

Add a comment to `ResourceLinkVolatile` explaining that `antiCache` is dropped whenever the link's page is addressed by a page-instance URL (`wicket/page?n…`), and that download freshness comes from the resource's caching headers (D2). Removing the parameter is harmless but would be an unrelated behaviour change in a maintenance branch.

## Risks / Trade-offs

- [Page ids grow to about nine digits in URLs] → They are only parsed by Wicket (`PageComponentInfo` uses `int`). Covered by WicketTester tests, plus a manual run in Estatio.
- [The seed wraps to 0 in January 2088] → A session started just before the wrap holds ids near `Integer.MAX_VALUE`, and a session started just after begins at 0. Their ranges stay disjoint unless the older one allocates ids long enough to wrap its own counter round to the newer one's range. That is the same rate assumption as before, so separation holds in practice. D2 still covers downloads.
- [The server clock steps backwards between two sessions of the same browser (NTP correction, a container on a skewed host)] → In that rare case D1's guarantee is weakened. D2 still prevents stale downloads from the cache. The general fix is the non-goal object-match check.
- [A session that allocates page ids faster than one per second for long periods (automated clients)] → Its id range could overlap a later session's. Such clients don't reuse a human's browser cache, and D2 covers downloads.
- [No-cache downloads re-fetch from the server every time] → Downloads are user-initiated and occasional, so the cost is negligible. The PDF.js inline view already works this way.
- [Overriding `nextPageId()` misses Wicket's `dirty(false)`] → The override calls `dirty(false)` explicitly. A test asserts that the session is marked dirty and that ids are consecutive.

## Migration Plan

1. Implement and test on the fork branch `CAUSEWAY-4083` (based on `origin/maintenance-branch` at `5754060c`), then merge to `maintenance-branch` and publish.
2. In Estatio, bump `isis.version` to the published build.
3. No data or configuration migration. On their next session, existing users get seed-range page ids, so their already-poisoned cache entries (small-id URLs) are never used again.
4. Rollback: revert Estatio's `isis.version`. The fork change is self-contained.

## Open Questions

(none open)

Resolved:
- `antiCache`: comment only (D3).
- Server-side object-match check (first Non-Goal): not pursued. It would live in different code from D1 and D2: Wicket request mapping or page resolution, ie a wrapping `IRequestMapper` registered in `CausewayWicketApplication`, or an `IRequestCycleListener.onRequestHandlerResolved` hook beside `WebRequestCycleForCauseway`. More importantly, it cannot cover the URLs that caused this defect. Download links, Ajax callbacks and the PDF.js document URL are all `wicket/page?n…` page-instance URLs, which carry no object identity to compare against. Only mounted render URLs (`/entity/<oid>?n`) carry an OID. D1 already stops those resolving to another session's page, because the page id is not found in the newer session, so Wicket builds a fresh page from the OID.
