## Context

The v4 SessionAuthenticator can prime a session on the first request, bypassing the sign-in page entirely.
When interception occurs, Wicket records an intercepted destination before transparent sign-in completes.
The v4 constructor currently discards that opportunity by restarting at home.

## Goals / Non-Goals

Restore bookmarkable requests while preserving form authentication and existing security checks.
Authentication providers and session creation remain outside this change.

## Decisions

Use Wicket's own continuation in the signed-in branch before the existing home restart.
A successful continuation throws a restart exception and a missing destination returns normally.
Use the v4 settings accessor and skip continuation when clearing is configured or an exception model is present.
This avoids maintaining a second redirect URL or recreating the authentication flow.

## Risks / Trade-offs

Revisiting a failing destination could loop, so exercise the exception guard alongside the clearing flag and both normal routes in WicketTester.
Stub pages exercise real Wicket redirects but external authentication still needs a browser check.

A suppressed account page cannot become accessible after authentication.
Use an ordinary restart to the registered sign-in page so Wicket never saves that route for replay.
