## Why

Users of the Wicket viewer sometimes download the wrong file. Estatio users reported that downloading an outgoing invoice's PDF (Invoices Out → Find Invoices By Invoice Number → the download icon in the PDF viewer toolbar) sometimes gave them the PDF of a different invoice. This creates a real risk of sending a customer someone else's invoice.

It was reproduced locally against Estatio (pinned to `maintenance-branch` `5754060c`). In the first session, page 8 showed invoice AT-18491 and its download was clicked. After signing in again (a new session, same browser), page 8 showed AT-18490. Its download icon delivered `…AT-TAPE A LOEI….pdf`, the AT-18491 file, from the browser cache. The server was never asked.

Three behaviours combine to cause this:

- **Download URLs identify only a page in the current session.** A download link is a listener on a stateful page, so Wicket's `PageInstanceMapper` encodes it as `wicket/page?<pageId>--<componentPath>`. That URL carries no object identity and no render count.
- **The intended cache-busting parameter is lost.** `Wkt.downloadLinkNoCache` creates a `ResourceLinkVolatile`, which adds `antiCache=<uuid>` to its URL. `PageInstanceMapper.mapHandler` builds the URL from the page id and component info only and drops page parameters, so the UUID never reaches the browser.
- **The response is cacheable for a year.** The panels serve a plain `ByteArrayResource`. `AbstractResource` defaults to `WebResponse.MAX_CACHE_DURATION`, so the response carries `Cache-Control: private, max-age=31536000` and `Pragma: cache`.

Wicket page ids are a per-session counter starting at 0. Every new session (daily sign-in, session timeout, redeploy) therefore reuses the same download URLs for different objects. The browser answers them from its cache.

The PDF.js inline viewer is not affected: its document URL carries `md5=<hash of the PDF>`, and it is served through `asBlobResourceNoCache` (`no-cache, no-store`).

## What Changes

- **Page ids are seeded from the session's start time.** `AuthenticatedWebSessionForCauseway` SHALL start its page id counter at the number of seconds elapsed since a fixed recent date when the session is created, instead of at 0. Both the seed and the counter cycle back to 0 at the end of the `int` range (first in 2088) rather than overflowing. A browser's successive sessions then use non-overlapping page id ranges, so any URL built from a page id (downloads, Ajax callbacks, the PDF.js document URL, page render URLs) is not reused across sessions. This also removes the case where a stale URL resolves to another object's page in a newer session.
- **Blob and clob downloads are not cacheable.** Responses to blob and clob download links (the standard blob/clob property panels and the PDF.js viewer's download links) SHALL be sent with caching disabled, so the browser re-fetches each download from the server.
- No change to how downloads look or behave for the user, apart from always receiving the current content.

## Capabilities

### New Capabilities
- `wicket-page-id-allocation`: how the Wicket viewer allocates page ids, so URLs built from page ids are not reused across a browser's successive sessions.
- `wicket-blob-download-caching`: the HTTP caching behaviour of blob and clob downloads served by the Wicket viewer and the PDF.js extension.

### Modified Capabilities

(none)

## Impact

- Code:
  - `viewers/wicket/viewer`: `AuthenticatedWebSessionForCauseway` (overrides `nextPageId()`), plus a small pure helper that computes the seed.
  - `viewers/wicket/ui`: `Wkt` (a shared non-caching `ByteArrayResource` factory), `CausewayBlobPanel`, `CausewayClobPanel`.
  - `extensions/vw/pdfjs/wicket/ui`: `PdfJsViewerPanel` (download links use the non-caching resource).
- Tests: unit tests for the seed helper, and WicketTester-based tests in `viewers/wicket/ui-test` for the response headers and session page ids.
- URLs: page ids in URLs grow from small numbers to about nine digits (eg `wicket/page?218214000-…`). Nothing parses them except Wicket itself.
- Browser cache: downloaded files are no longer stored for a year, so repeat downloads always go to the server. That is negligible for user-initiated downloads.
- Applications: any Causeway 2.x app using the Wicket viewer gets the fix without configuration. Estatio is the motivating consumer and picks it up by bumping its `isis.version`.
- No API, configuration or dependency changes.
