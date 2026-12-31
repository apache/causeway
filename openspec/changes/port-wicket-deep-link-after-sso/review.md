# Independent review of port-wicket-deep-link-after-sso

Baseline `1c73844eb9c` precedes proposal `1e0d12ba1b3`.
Initial review through `018c773bb23`, including implementation `e5dc58ecb8e`, delta requirements, tasks and manual tests.
Refreshed through `a085da5be74`, including fix `1f25b94be7b`, the updated requirements, tests and MT-6.
There were no local changes at either review start.

## Regressions introduced by this change

No unresolved regressions.

### P1 — Avoid replaying suppressed account pages (resolved)

Original finding at `018c773bb23` follows.

`viewers/wicket/ui/src/main/java/org/apache/causeway/viewer/wicket/ui/pages/login/WicketSignInPage.java:52` now resumes any intercepted request when signed in with the default clearing setting and no exception.
The routes remain mounted at `viewers/wicket/viewer/src/main/java/org/apache/causeway/viewer/wicket/viewer/wicketapp/CausewayWicketApplication.java:292` and line 294.
With sign-up or password reset suppressed, an authenticated request for `/signup` or `/password/reset` intercepts to sign-in and records that same URL.
See `viewers/wicket/ui/src/main/java/org/apache/causeway/viewer/wicket/ui/pages/accmngt/signup/RegistrationFormPage.java:47` and `viewers/wicket/ui/src/main/java/org/apache/causeway/viewer/wicket/ui/pages/accmngt/password_reset/PasswordResetPage.java:51`.
The baseline restarted at home, whereas the new continuation sends the browser back to the suppressed page, which intercepts again indefinitely.
Use a normal restart without capturing a destination for disabled features and test both routes with a signed-in session.

**Disposition** — Resolved by `1f25b94be7b`.

`viewers/wicket/ui/src/main/java/org/apache/causeway/viewer/wicket/ui/pages/accmngt/signup/RegistrationFormPage.java:44` and `viewers/wicket/ui/src/main/java/org/apache/causeway/viewer/wicket/ui/pages/accmngt/password_reset/PasswordResetPage.java:52` now restart at the registered sign-in page without storing either route.
Both production constructors are exercised by `viewers/wicket/ui-test/src/test/java/org/apache/causeway/viewer/wicket/ui/pages/login/WicketSignInPageOriginalDestinationTest.java:103` and line 108.

## Pre-existing defects

No separate findings.

## Verification and open questions

Reviewed the Git diff and callers, checked the baseline and ran `git diff --check 1c73844eb9c..018c773bb23` successfully.
The coordinator's Maven verification log shows four passing continuation tests and a successful build.
On refresh, reviewed the follow-up diff, ran `git diff --check 1c73844eb9c..a085da5be74` successfully and checked the coordinator's focused Maven log showing six passing tests.
Full verification was still running at refresh time.
No outstanding requirement gaps found.
The fixture uses a stub sign-in page, so live SSO, expiry, interactive authentication and browser redirects remain unverified.
