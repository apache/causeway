## 1. Reproduce

- [x] 1.1 Add a WicketTester-based test in `viewers/wicket/ui-test` that clicks a blob download link and asserts the response headers. Confirm it currently fails. (Done as `BlobOrClobDownloadCachingTest`: it clicks a `ResourceLinkVolatile` serving the panel's resource via the package-private seam `CausewayBlobPanel.downloadResourceFor(Blob)`, since rendering the panel itself needs a full `ScalarModel`. It failed with `Cache-Control: private`, without `no-store`.)
- [x] 1.2 Add the same kind of test for the PDF.js viewer's toolbar download link, and confirm it currently fails. (The pdfjs wicket ui module has no test tree, so `PdfJsViewerPanel` now uses the same `Wkt.byteArrayResourceNoCache` factory that `BlobOrClobDownloadCachingTest.sharedFactoryIsNotCacheable` covers. The failure was already reproduced against Estatio, where the PDF.js download returned `Cache-Control: private, max-age=31536000`. It is re-verified end to end in 5.2.)
- [x] 1.3 Add a test that two newly created `AuthenticatedWebSessionForCauseway` instances both allocate page id 0 first. Confirm it shows the current collision. (`AuthenticatedWebSessionForCauseway_PageIds` failed before the override with `expected: <218214000> but was: <0>`, and a session 2 h later reused the earlier session's ids.)

## 2. Seed page ids from the session's creation time (D1)

- [x] 2.1 Add a small pure helper in `viewers/wicket/viewer` (done as `PageIdSequence.seedAt(Instant)` / `startingAt(Clock)`) returning the elapsed seconds modulo 2^31 (`Math.floorMod(seconds, 1L << 31)`). Unit tests: base date → 0; 2026-11-30T15:00:00Z → 218,214,000; base + 2,147,483,647 s → 2,147,483,647; base + 2,147,483,648 s → 0; base + 2,147,483,658 s → 10.
- [x] 2.2 In `AuthenticatedWebSessionForCauseway`, add an `AtomicInteger` page id sequence (held by the serializable `PageIdSequence`) seeded from the helper (with `Clock.systemUTC()`) at construction. Override `nextPageId()` to call `dirty(false)` and then `getAndUpdate(i -> i == Integer.MAX_VALUE ? 0 : i + 1)`. Add a package-private constructor or seam that takes the seed, for tests.
- [x] 2.3 Tests: the first id equals the seed; ids are consecutive; the session is marked dirty; sessions seeded at T1 and T1 + 7200 s don't overlap when the first allocates 50 ids; a session seeded at `Integer.MAX_VALUE` allocates `Integer.MAX_VALUE` then 0 (never negative). Make 1.3 pass, updated to the new expectation.
- [x] 2.4 WicketTester test (`AuthenticatedWebSessionForCauseway_StalePageUrl`, using a simple page with a link instead of an entity page): render a page, then replay a listener URL carrying a page id from an earlier session's range. Assert it is not resolved to a page of the current session (it fails as page-expired, or a render URL falls back to a fresh bookmarkable page).

## 3. Serve blob and clob downloads with caching disabled (D2)

- [x] 3.1 Add `Wkt.byteArrayResourceNoCache(mimeType, bytes, filename)`, returning a `ByteArrayResource` whose `configureResponse` calls `super` and then `response.disableCaching()`.
- [x] 3.2 Use it in `CausewayBlobPanel.newResource` and `CausewayClobPanel.newResource`.
- [x] 3.3 Use it in `PdfJsViewerPanel.asBlobResource` (regular and compact frame download links). Express `asBlobResourceNoCache` with it where that keeps behaviour identical (inline, `application/pdf`).
- [x] 3.4 Add a comment (only) to `ResourceLinkVolatile` noting that `antiCache` is dropped for page-instance URLs, and that freshness comes from the resource's caching headers (design D3).
- [x] 3.5 Make 1.1 and 1.2 pass: `Cache-Control` includes `no-store` with no positive `max-age`, and `Content-Type` and `Content-Disposition` are unchanged.

## 4. Regression checks

- [x] 4.1 Run the existing `viewers/wicket` module tests (ui, ui-test, viewer) and the pdfjs extension tests. Confirm there are no regressions, including the CAUSEWAY-4078 sign-in original-destination tests. (ui-test 120 passed; viewer 19 passed, 1 pre-existing `@DisabledIfRunningWithSurefire`; pdfjs metamodel 4 passed. The new viewer test classes are named `*Test` so the default `**/*Test*.java` include runs them.)
- [x] 4.2 Build the affected modules with the `AGENTS.md` build flags (`-Drevision=2.2.0-SNAPSHOT -Dmaven.compiler.release=11 …`).

## 5. Verify in Estatio

- [x] 5.1 Publish the `maintenance-branch` build. In Estatio (branch `PF-125`), bump `isis.version` to it. (`2.2.0.20261130-1648.ISIS-4083.a1e97601`, Estatio commit `025fb2cd4f`.)
- [x] 5.2 Re-run the Playwright repro (`.playwright-mcp/new-session-collide.js`): download invoice A on page N, sign in again, open invoice B, then download. Expected: B's PDF is delivered, and the download response has `Cache-Control: no-cache, no-store`. (Run with `.playwright-mcp/verify-fix.js`: session 1 showed AT-18490 and downloaded the Maxi Zoo PDF from `page?218221494--…-download`; session 2 showed AT-18491 and downloaded the Tape à l'Oeil PDF from `page?218221512--…-download`. Both downloads were `no-cache, no-store`.)
- [x] 5.3 Check that page ids in URLs are now in the seed range (about 218M) and that ordinary navigation, Ajax tabs, the PDF.js inline viewer and the sign-in deep link still work. (Ids ≈ 218.22M, matching 17:04Z. Menu action, FRA tab via Ajax and the inline viewer (`no-cache, no-store`, canvas rendered 665×940) all worked. The deep link `/wicket/entity/…InvoiceForLease:435594` → `/login` → back to ET-1982. Only pre-existing console noise: favicon 404 and the jQuery unload policy.)
- [x] 5.4 In a browser that still holds an old year-long cached small-id download entry, confirm that a new session never requests that URL, so the stale file is not served. (Across both new-build sessions, no `page?<1-4 digits>--…-download` request was made. Caveat: the Playwright browser may have restarted since the original repro, so whether its old cache entry was still present is unconfirmed. The mechanism, that new sessions never request small-id URLs, is confirmed.)
