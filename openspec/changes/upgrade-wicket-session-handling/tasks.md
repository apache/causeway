## 1. Reproduce the session regression

- [x] 1.1 Add a servlet integration fixture using a bound anonymous session, the viewer session authenticator and a known test user.
- [x] 1.2 Hold one validated response before headers and assert that a parallel request and a subsequent request with the same authenticated cookie retain the user.
- [x] 1.3 Confirm that the overlap test passes on 11.0.0 and fails on uncorrected 11.1.0 using a temporary Maven version override.

## 2. Separate sign-in from session validation

- [x] 2.1 Keep per-request validation and test that a rejected context cannot open an interaction even when Wicket reports a signed-in user.
- [x] 2.2 Avoid repeated sign-in for continuing authentication and cover equivalent external contexts, principal changes and explicit reauthentication.
- [x] 2.3 Prevent invalidation callbacks from initiating sign-in and verify session logging, logout and expiry.

## 3. Upgrade and verify Wicket

- [x] 3.1 Set the BOM's `wicket.version` to 11.1.0 and check resolved Apache Wicket versions in the viewer and UI tests.
- [x] 3.2 Verify ID renewal on first bound sign-in, repeat credential sign-in and external identity changes, including rejection of superseded cookies.
- [x] 3.3 Run the overlap regression and `mvn -pl viewers/wicket/viewer,viewers/wicket/ui-test -am verify` on Java 21, including original-destination tests.
- [x] 3.4 Exercise overlapping Ajax requests, sign-out, expiry and transparent sign-in to a protected deep link in a running viewer.
