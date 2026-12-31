# CAUSEWAY-4078 verification

These checks cover the Wicket UI sign-in change and its UI test module.
From the repository root with Java 21, run `mvn -pl viewers/wicket/ui-test -am -Dtest=WicketSignInPageOriginalDestinationTest -Dsurefire.failIfNoSpecifiedTests=false test`.
The fixture uses an intercepted protected page and a stub sign-in page with real Wicket request handling.
No database or external identity provider is required for this command.

For browser checks use a running v4 Wicket application with external authentication, a test account and an entity that account can view.
Copy its bookmarkable URL from the address bar and confirm it is distinct from home.
Use the browser network log to check for the sign-in redirect.
If the session is primed on the initial request, record that the sign-in branch was bypassed and use the fixture to exercise interception.
Use a fresh browser profile for each case.
Restore the original configuration and close the test sessions afterwards.
All browser expectations are *unverified*.

## MT-1 — Already-signed-in user continues to original destination

**Given** an active identity provider session but no Wicket session and the default clearing setting.

**When** opening the saved URL, then expiring only the application session and reopening the URL.

**Then** both requests end on the same requested entity.

Result:

## MT-2 — Home page fallback without original destination

**Given** a signed-in user without a pending request.

**When** visiting the sign-in page directly.

**Then** the viewer displays home.

Result:

## MT-3 — Configured home page fallback

**Given** the application restarted with `causeway.viewer.wicket.clear-original-destination=true`.

**When** repeating MT-1.

**Then** the viewer displays home after the intercept.

Result:

## MT-4 — No continuation when reporting an exception

**Given** the WicketTester fixture with an intercepted page and exception reporting enabled.

**When** running `whenReportingExceptionDoesNotContinueToOriginalDestination` with the command above.

**Then** Wicket renders the stub home page without retrying the protected page.

Result:

## MT-5 — Interactive sign-in unchanged

**Given** a form-login deployment with default settings and a signed-out browser.

**When** opening the saved entity URL and submitting valid credentials.

**Then** the viewer displays the requested entity.

Result:

## MT-6 — Suppressed account pages cannot become return destinations

**Given** a signed-in user with no pending destination and both `causeway.viewer.common.signin.suppress-sign-up` and `causeway.viewer.common.signin.suppress-password-reset` set to true.

**When** visiting `/signup` and `/password/reset` relative to the Wicket mount in separate sessions.

**Then** each route leads to home via sign-in without a redirect back to the suppressed page.

Result:
