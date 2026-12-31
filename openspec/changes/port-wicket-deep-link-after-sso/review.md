# Independent review of port-wicket-deep-link-after-sso

Baseline `1c73844eb9c` precedes proposal `1e0d12ba1b3`.
Reviewed through `018c773bb23`, including implementation `e5dc58ecb8e`, delta requirements, tasks and manual tests.
There were no local changes at review start.

## Regressions introduced by this change

### P1 — Avoid replaying suppressed account pages

`viewers/wicket/ui/src/main/java/org/apache/causeway/viewer/wicket/ui/pages/login/WicketSignInPage.java:52` now resumes any intercepted request when signed in with the default clearing setting and no exception.
The routes remain mounted at `viewers/wicket/viewer/src/main/java/org/apache/causeway/viewer/wicket/viewer/wicketapp/CausewayWicketApplication.java:292` and line 294.
With sign-up or password reset suppressed, an authenticated request for `/signup` or `/password/reset` intercepts to sign-in and records that same URL.
See `viewers/wicket/ui/src/main/java/org/apache/causeway/viewer/wicket/ui/pages/accmngt/signup/RegistrationFormPage.java:47` and `viewers/wicket/ui/src/main/java/org/apache/causeway/viewer/wicket/ui/pages/accmngt/password_reset/PasswordResetPage.java:51`.
The baseline restarted at home, whereas the new continuation sends the browser back to the suppressed page, which intercepts again indefinitely.
Use a normal restart without capturing a destination for disabled features and test both routes with a signed-in session.

## Pre-existing defects

No separate findings.

## Verification and open questions

Reviewed the Git diff and callers, checked the baseline and ran `git diff --check 1c73844eb9c..018c773bb23` successfully.
The coordinator's Maven verification log shows four passing continuation tests and a successful build.
The stub protected page allows entry on retry, unlike a disabled feature.
No other requirement gaps found.
The redirect loop is inferred from code and was not exercised in a browser.
Live SSO, expiry and interactive authentication remain unverified.
