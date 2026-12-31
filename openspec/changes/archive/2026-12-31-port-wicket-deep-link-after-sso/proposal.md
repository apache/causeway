## Why

CAUSEWAY-4078 fixes deep links lost when external authentication completes between a protected request and Wicket sign-in.
The v4 sign-in page still sends an already authenticated session straight home.

## What Changes

- Resume the intercepted request after transparent authentication, including after session expiry.
- Avoid redirect loops on suppressed account pages.
- Preserve the home fallback, exception guard, destination clearing preference and interactive login.

## Capabilities

### New Capabilities

- `wicket-sign-in-original-destination` defines routing after an intercepted request.

### Modified Capabilities

None.

## Impact

Port maintenance commit `2bc5478983b` to Wicket UI and UI tests using the existing v4 configuration and Wicket APIs.
