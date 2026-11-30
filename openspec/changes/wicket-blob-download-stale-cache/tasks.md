## 1. Reproduce

- [ ] 1.1 Add a WicketTester-based test in `viewers/wicket/ui-test` that renders a blob property's download link (`CausewayBlobPanel`) and clicks it, then asserts the response headers. Confirm it currently fails: `Cache-Control: private, max-age=31536000`.
- [ ] 1.2 Add the same kind of test for the PDF.js viewer's toolbar download link (`PdfJsViewerPanel`, in the pdfjs wicket ui module's tests or `ui-test`), and confirm it currently fails.
- [ ] 1.3 Add a test that two newly created `AuthenticatedWebSessionForCauseway` instances both allocate page id 0 first. Confirm it shows the current collision.

## 2. Seed page ids from the session's creation time (D1)

- [ ] 2.1 Add a small pure helper in `viewers/wicket/viewer` (eg `PageIdSeed.secondsSince2020(Clock)`) returning the elapsed seconds modulo 2^31 (`Math.floorMod(seconds, 1L << 31)`). Unit tests: base date → 0; 2026-11-30T15:00:00Z → 218,214,000; base + 2,147,483,647 s → 2,147,483,647; base + 2,147,483,648 s → 0; base + 2,147,483,658 s → 10.
- [ ] 2.2 In `AuthenticatedWebSessionForCauseway`, add an `AtomicInteger` page id sequence seeded from the helper (with `Clock.systemUTC()`) at construction. Override `nextPageId()` to call `dirty(false)` and then `getAndUpdate(i -> i == Integer.MAX_VALUE ? 0 : i + 1)`. Add a package-private constructor or seam that takes the seed, for tests.
- [ ] 2.3 Tests: the first id equals the seed; ids are consecutive; the session is marked dirty; sessions seeded at T1 and T1 + 7200 s don't overlap when the first allocates 50 ids; a session seeded at `Integer.MAX_VALUE` allocates `Integer.MAX_VALUE` then 0 (never negative). Make 1.3 pass, updated to the new expectation.
- [ ] 2.4 WicketTester test: render an entity page, then replay a listener URL carrying a page id from an earlier session's range. Assert it is not resolved to a page of the current session (it fails as page-expired, or a render URL falls back to a fresh bookmarkable page).

## 3. Serve blob and clob downloads with caching disabled (D2)

- [ ] 3.1 Add `Wkt.byteArrayResourceNoCache(mimeType, bytes, filename)`, returning a `ByteArrayResource` whose `configureResponse` calls `super` and then `response.disableCaching()`.
- [ ] 3.2 Use it in `CausewayBlobPanel.newResource` and `CausewayClobPanel.newResource`.
- [ ] 3.3 Use it in `PdfJsViewerPanel.asBlobResource` (regular and compact frame download links). Express `asBlobResourceNoCache` with it where that keeps behaviour identical (inline, `application/pdf`).
- [ ] 3.4 Add a comment (only) to `ResourceLinkVolatile` noting that `antiCache` is dropped for page-instance URLs, and that freshness comes from the resource's caching headers (design D3).
- [ ] 3.5 Make 1.1 and 1.2 pass: `Cache-Control` includes `no-store` with no positive `max-age`, and `Content-Type` and `Content-Disposition` are unchanged.

## 4. Regression checks

- [ ] 4.1 Run the existing `viewers/wicket` module tests (ui, ui-test, viewer) and the pdfjs extension tests. Confirm there are no regressions, including the CAUSEWAY-4078 sign-in original-destination tests.
- [ ] 4.2 Build the affected modules with the `AGENTS.md` build flags (`-Drevision=2.2.0-SNAPSHOT -Dmaven.compiler.release=11 …`).

## 5. Verify in Estatio

- [ ] 5.1 Publish the `maintenance-branch` build. In Estatio (branch `PF-125`), bump `isis.version` to it.
- [ ] 5.2 Re-run the Playwright repro (`.playwright-mcp/new-session-collide.js`): download invoice A on page N, sign in again, open invoice B, then download. Expected: B's PDF is delivered, and the download response has `Cache-Control: no-cache, no-store`.
- [ ] 5.3 Check that page ids in URLs are now in the seed range (about 218M) and that ordinary navigation, Ajax tabs, the PDF.js inline viewer and the sign-in deep link still work.
- [ ] 5.4 In a browser that still holds an old year-long cached small-id download entry, confirm that a new session never requests that URL, so the stale file is not served.
