## Why

The MOTD capability implemented and refined on `maintenance-branch` is absent from `main`, leaving the active development line without the same application-defined operational notice facility.
CAUSEWAY-4051 will port that proven behavior, including the follow-up dialog, stacking, footer-alignment, and highlighting fixes, while adapting it to the current `main` codebase.

## What Changes

- Create the implementation branch `CAUSEWAY-4051` from the latest `origin/main` and perform the port there rather than on `maintenance-branch` or the existing local `main` worktree.
- Add an applib SPI through which an application can provide at most one message of the day with a plain-text title, trusted HTML detail, a display start instant, and a positive display duration.
- Add a highlighted Wicket footer banner that displays an active message title and opens its detailed HTML in a dismissible dialog when activated.
- Evaluate message activity at page-render time using `ClockService` and a half-open interval from the display start, inclusive, until the start plus the duration, exclusive.
- Preserve right alignment of the footer credits and controls when no MOTD is active, and allow the MOTD and history dropdown to coexist when both are enabled.
- Port the maintenance-branch modal fixes so the dialog renders its detail and remains above its backdrop without placing application-specific CSS in `application.css`.
- **BREAKING** Change `causeway.viewer.wicket.bookmarked-pages.show-drop-down-on-footer` to default to `false`, while retaining the property so applications can opt back in.
- Update tests and documentation for the public API, scheduling semantics, trusted-HTML boundary, footer behavior, and configuration default.

## Capabilities

### New Capabilities

- `wicket-footer-motd`: Defines the application-provided, time-limited MOTD contract and its highlighted title banner, dismissible detail dialog, render-time scheduling, footer layout, and history-dropdown coexistence behavior.

### Modified Capabilities

None.

## Impact

- Adds public `MessageOfTheDay` and `MessageOfTheDayProvider` applib types and exports their package from the applib module.
- Affects Wicket footer composition, Ajax modal rendering, component-scoped styling, tests, and Wicket viewer documentation.
- Changes the default value of the existing footer history-dropdown configuration property.
- Ports the behavior from maintenance commits `d03e1269e20`, `1f464a3d0d7`, and `a08bda89b25`, adapted for the current `main` dependencies and APIs rather than blindly cherry-picking them.
- Introduces no new external dependency and continues to treat provider-supplied detail HTML as trusted, unsanitized application content.
