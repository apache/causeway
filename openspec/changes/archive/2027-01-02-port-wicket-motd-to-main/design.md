## Context

`maintenance-branch` implements the complete MOTD capability in commits `d03e1269e20`, `1f464a3d0d7`, and `a08bda89b25`, but `main` has continued to evolve independently and does not contain those changes.
The maintenance implementation spans regular applib, core configuration, Wicket footer composition, modal markup and JavaScript, component CSS, tests, module exports, and documentation.
The follow-up commits are part of the required behavior because they fix a modal hidden behind its backdrop, missing modal body markup, loss of right-aligned footer controls when no message exists, and insufficient banner prominence.
The current `main` branch uses record-style configuration and value APIs and Wicket Bootstrap 7.x, so CAUSEWAY-4051 requires a semantic port rather than a blind cherry-pick.

## Goals / Non-Goals

**Goals:**

- Reproduce the complete maintenance-branch MOTD contract and user-visible behavior on `main`.
- Follow current `main` Java, configuration, nullness, module, Wicket, and testing conventions.
- Keep the SPI viewer-neutral while implementing its first presentation in the Wicket footer.
- Preserve safe footer layout and usable modal behavior whether a provider, active message, or history dropdown is present or absent.
- Keep MOTD presentation styling component-scoped so applications need no `application.css` changes.

**Non-Goals:**

- Do not add MOTD administration, persistence, message history, localization, prioritization, or multiple simultaneous messages.
- Do not add automatic browser-side polling or timers to activate or expire a message on an otherwise idle page.
- Do not sanitize provider-supplied detail HTML or accept untrusted end-user HTML.
- Do not add MOTD support to non-Wicket viewers as part of this change.
- Do not redesign the footer beyond the space and alignment needed for the MOTD and existing controls.

## Decisions

### Base the implementation branch on the latest origin/main

Implementation will use a dedicated `CAUSEWAY-4051` branch created from the latest fetched `origin/main` in a clean worktree.
The existing local `main` worktree and its unrelated uncommitted changes will not be used as the implementation base or altered by this change.
Branching from the current local `main` was rejected because it is behind `origin/main` and contains unrelated worktree changes.

### Port behavior, not commit text

The three maintenance commits will be treated as the behavioral and regression reference, while each change will be reapplied against the current `main` APIs and source conventions.
This avoids importing obsolete 2.x accessor, configuration, dependency, or test patterns while retaining all fixes discovered after the initial implementation.
Blind cherry-picking was rejected because `main` has diverged substantially and uses newer Wicket Bootstrap and record-oriented APIs.

### Define the SPI in regular applib

Regular applib will expose an immutable serializable `MessageOfTheDay` value and a functional `MessageOfTheDayProvider` that returns `Optional<MessageOfTheDay>`.
The value will carry title, trusted detail HTML, display start, and positive display duration, and it will derive the exclusive display end and expose an activity predicate.
The implementation will use current `main` value-type and accessor conventions while preserving the four-input construction model and the maintenance-branch validation semantics.
A Wicket-specific provider was rejected because application scheduling data is not inherently tied to a viewer.

### Model scheduling as a half-open interval

A message is active when the framework clock is greater than or equal to `displayFrom` and strictly less than `displayFrom + displayDuration`.
Construction will reject null inputs, zero or negative duration, and an end instant that cannot be represented.
The half-open interval avoids overlap at exact boundaries and matches established scheduling semantics.
Storing separate independently supplied start and end instants was rejected because it permits contradictory ranges.

### Resolve the candidate during each Wicket render

`MessageOfTheDayPanel` will look up the optional provider and evaluate its current candidate through `ClockService` during component configuration for each render.
The panel will hide itself when the provider is absent, the provider returns empty, or the candidate is inactive.
This lets an existing page instance observe a changed, newly active, or expired message on its next request without adding polling.
Resolving only during component initialization was rejected because a long-lived Wicket page would retain stale MOTD state.

### Render a prominent but component-scoped footer banner

An active title will be escaped as text and rendered as a keyboard-accessible Ajax link in a red banner with white text, compact spacing, rounded corners, and truncation for constrained widths.
The MOTD component will contribute its own packaged CSS only when rendered, so no application-level `application.css` rule is required.
A permanent flex wrapper in `FooterPanel` will reserve the remaining footer space even when the MOTD panel itself is invisible, preserving right alignment of credits, version, warnings, and theme controls.
Global footer or application CSS was rejected because it would leak an optional component's styling into applications and themes.

### Use dedicated modal markup outside the fixed-footer stacking context

Activating the title will populate the existing Bootstrap-based `ModalDialog` with the escaped title and trusted, unescaped detail HTML.
A dedicated MOTD modal subclass and `<wicket:extend>` markup will provide the concrete `content` component required for the modal body.
The rendered modal element will be moved to the document body before interaction so the fixed footer cannot trap it below Bootstrap's backdrop stacking context.
The dialog will retain Bootstrap close controls and keyboard behavior and must be dismissible while displaying its detail above the backdrop.
Raising the entire footer z-index was rejected because it would leave unrelated footer controls above and potentially interactive through the backdrop.

### Retain the history option but default it off

The existing `causeway.viewer.wicket.bookmarked-pages.show-drop-down-on-footer` property will remain available with its default changed from `true` to `false`.
Explicitly enabling it will continue to render the history dropdown alongside an active MOTD.
Removing the property was rejected because applications may still rely on footer history navigation.

### Treat detail HTML as a trusted boundary

The title will always be escaped, while detail HTML will be rendered without escaping or sanitization.
API and viewer documentation will state that providers must supply trusted application-authored HTML.
Automatic sanitization was rejected because it would introduce policy questions and potentially a new dependency beyond the scope of this port.

## Risks / Trade-offs

- [Risk] Main's newer Wicket Bootstrap version may initialize or relocate modal elements differently from the maintenance branch. → Mitigation: adapt the implementation to the resolved 7.x API and verify body content, backdrop order, close control, Escape handling, and repeat opening in a running Wicket application.
- [Risk] Trusted HTML can execute malicious markup if an application passes untrusted input. → Mitigation: make the trust boundary explicit in API documentation and tests, escape the title, and avoid presenting this SPI as an end-user input channel.
- [Risk] A page left idle will not reflect activation or expiry at the exact instant. → Mitigation: document render-time semantics and refresh state on every subsequent Wicket render.
- [Risk] Changing the history-dropdown default alters existing footer presentation. → Mitigation: mark the change as breaking and document the existing property as the opt-in migration path.
- [Risk] Footer layout and colors may vary across Bootstrap themes. → Mitigation: keep styles narrowly scoped, use established Bootstrap danger colors and compact relative spacing, and verify with representative themes and narrow widths.
- [Risk] A direct source port may accidentally omit one of the two follow-up fixes. → Mitigation: include regression coverage for modal content, stacking, dismissal, inactive-message layout, and highlighted active-message styling.

## Migration Plan

1. Fetch `origin/main` and create a clean `CAUSEWAY-4051` branch and worktree directly from the fetched remote-tracking commit.
2. Reapply the applib contract, exports, tests, and documentation against current `main` conventions.
3. Reapply the Wicket panel, dedicated modal markup, body relocation, permanent footer spacer, component CSS, configuration default, and regression tests.
4. Run focused applib, core configuration, Wicket UI, and Wicket UI-test builds before broader verification.
5. Applications that require footer history will set `causeway.viewer.wicket.bookmarked-pages.show-drop-down-on-footer=true`.
6. Applications that want MOTD support will register one `MessageOfTheDayProvider` and ensure `detailHtml` is trusted.
7. Rollback consists of reverting the CAUSEWAY-4051 implementation and restoring the history-dropdown default, with no persisted-data migration required.

## Open Questions

None.
