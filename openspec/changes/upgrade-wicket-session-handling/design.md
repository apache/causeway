## Context

`WebRequestCycleForCauseway.onBeginRequest()` asks `SessionAuthenticator` to determine the interaction context.
An external filter can supply a context on every request.
After validating the context, `AuthenticatedWebSessionForCauseway.getInteractionContext()` always calls `signIn(true)`.

In 11.0.0 this overload sets a flag.
[Wicket's change to credentialless sign-in](https://github.com/apache/wicket/commit/b9ebd939309eec947f53f50bd3898ca3bd4eda50) renews the ID of a bound session on every true call.
The servlet container stops recognising the previous ID before the client receives the response.

A Tomcat 11.0.30 probe used the real Causeway session and authenticator with a primed test context and mocked services.
It held an authenticated response open while a second request sent the same cookie.

| Wicket configuration | ID renewed at primed login | ID renewed on routine request | Overlapping request |
| --- | --- | --- | --- |
| 11.0.0 | No | No | Signed in |
| 11.1.0 | Yes | Yes | Anonymous |
| Only wicket-auth-roles upgraded | Yes | Yes | Anonymous |
| 11.1.0 with repeated sign-in guarded | Yes | No | Signed in |

In each case the session worked with the cookie available after the held response completed.
This establishes a race during session lookup.
The original application's redirect sequence remains unverified.

## Goals / Non-Goals

**Goals**

Upgrade the managed Wicket modules together and preserve authenticated access during routine concurrent requests.
Retain session fixation protection at authentication boundaries.

**Non-Goals**

Leave timeout settings, identity providers, WicketStuff versions and original-destination routing unchanged.
Avoid introducing a grace period for old session IDs.

## Decisions

### Separate validation from sign-in

Keep the existing per-request authentication manager check inside the synchronized session path.
Only initiate boolean sign-in when a valid context establishes authentication.
For an already signed-in session with the same authenticated identity, return the validated context directly.
The probe's simple `!isSignedIn()` guard demonstrates the mechanism but cannot distinguish a change of principal.

Check the previous authenticated identity before replacing a primed context.
Use the authenticated principal and authentication source, since external filters can supply a new context object on each request and impersonation is applied later.
Treat an actual switch of authenticated identity as a new authentication boundary.
Leave explicit credential authentication with Wicket, including repeat sign-ins.
Keep invalidation and logout logging free of sign-in side effects.

Disabling session ID renewal globally would also suppress protection at login.
Extending the timeout cannot fix a cookie that has already been superseded.

### Verify at the HTTP boundary

Use a real servlet container and two requests with the same authenticated cookie.
Pause the first after validation and before response headers, then complete the second before releasing the first.
Bound the wait and release it on failure.
Assert the authenticated identity on both requests and on the next request with the original authenticated cookie.
A unit test alone cannot observe the container's session lookup.

## Risks / Trade-offs

- A stale signed-in flag could mask an invalid context → exercise rejected contexts and genuine session expiry.
- Repeated external priming could appear to be a new login → test equivalent contexts and a real change of identity separately.
- A cached session ID could become stale after legitimate renewal → check login and logout correlation without logging raw cookies.
- A minimal fixture omits application filters → exercise a running viewer with form and transparent authentication.

## Migration Plan

Ship the viewer correction and managed Wicket upgrade together.
If verification fails, retain the previous aligned Wicket version until the regression is resolved.
