## Why

[CAUSEWAY-4085](https://issues.apache.org/jira/browse/CAUSEWAY-4085) reports premature logouts after the Wicket 11.1.0 upgrade, which Causeway [reverted](https://github.com/apache/causeway/commit/b6e66982640).
A local reproduction showed that a routine request can renew the session ID before the browser receives the replacement cookie, leaving an overlapping request anonymous.

## What Changes

- Upgrade the managed Apache Wicket modules from 11.0.0 to 11.1.0.
- Keep the session ID stable when the viewer validates an existing sign-in, including during overlapping requests.
- Preserve session ID renewal at authentication and the existing checks for invalid or expired sessions.
- Add regression coverage for both the servlet cookie behaviour and the viewer's authentication decisions.

## Capabilities

### New Capabilities

- `wicket-session-continuity` defines how the viewer distinguishes an established session from a fresh sign-in and handles concurrent requests.

### Modified Capabilities

None.

## Impact

The change affects the v4 BOM, the Wicket viewer's request and session integration, and its tests.
Applications keep their existing authentication providers, timeout settings and sign-in redirect behaviour.
No public API or configuration change is planned.
