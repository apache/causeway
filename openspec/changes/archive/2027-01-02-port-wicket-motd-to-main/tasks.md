## 1. Port Baseline

- [x] 1.1 Fetch `origin/main` and create a clean `CAUSEWAY-4051` branch and worktree directly from the latest fetched remote-tracking commit without altering the existing local `main` worktree or its unrelated changes.
- [x] 1.2 Compare maintenance commits `d03e1269e20`, `1f464a3d0d7`, and `a08bda89b25` with the `CAUSEWAY-4051` branch, and map every affected applib, configuration, Wicket, test, module, and documentation file to its current equivalent.
- [x] 1.3 Confirm the resolved `main` Java, nullness, record/accessor, Wicket Bootstrap 7.x, and test conventions that the semantic port must follow.

## 2. Applib MOTD Contract

- [x] 2.1 Add the immutable serializable `MessageOfTheDay` applib value using current `main` conventions, with four-input construction, required-input validation, positive-duration validation, derived-end overflow handling, exclusive display end, and half-open `isActiveAt` semantics.
- [x] 2.2 Add the functional `MessageOfTheDayProvider` applib SPI returning an optional candidate message, including package documentation and trusted-HTML security guidance.
- [x] 2.3 Export the MOTD package through applib module metadata and update any API indexes or module declarations required by `main`.
- [x] 2.4 Add applib unit tests for valid construction, null inputs, non-positive duration, derived-end overflow, and activity before, at, during, and at the end of the interval.

## 3. Wicket Footer MOTD

- [x] 3.1 Add `MessageOfTheDayPanel` and markup that resolve the optional provider during each render, evaluate candidates with `ClockService`, escape the title, and hide inactive or absent messages.
- [x] 3.2 Integrate the panel into `FooterPanel` with a permanent flexible wrapper that preserves right alignment without an active MOTD and permits coexistence with the history dropdown.
- [x] 3.3 Add a dedicated MOTD modal subclass and `<wicket:extend>` markup so the dialog renders the escaped title and trusted, unescaped detail body.
- [x] 3.4 Relocate the MOTD modal element outside the fixed-footer stacking context and verify that the close control, configured keyboard dismissal, backdrop cleanup, and repeat opening work with Wicket Bootstrap 7.x.
- [x] 3.5 Add component-scoped MOTD CSS for the danger-red background, white lettering, margin, padding, rounded corners, hover/focus state, flexible sizing, and single-line ellipsis without requiring `application.css` changes.

## 4. Configuration, Tests, and Documentation

- [x] 4.1 Change the record-based `causeway.viewer.wicket.bookmarked-pages.show-drop-down-on-footer` default to `false` while retaining explicit `true` opt-in behavior.
- [x] 4.2 Add Wicket tests for absent and empty providers, inactive and active intervals, render-time candidate changes and expiry, escaped titles, trusted detail HTML, concrete modal content markup, body-relocation JavaScript, and history coexistence.
- [x] 4.3 Add footer markup and styling regression coverage for the permanent spacer, right-aligned controls without an MOTD, highlighted active banner, constrained-width truncation, and no banner when inactive.
- [x] 4.4 Update applib and Wicket viewer documentation for provider registration, scheduling semantics, idle-page refresh behavior, the trusted-HTML boundary, banner presentation, dialog behavior, and the changed history-dropdown default.
- [x] 4.5 Add a migration note explaining that applications can restore footer history with `show-drop-down-on-footer=true` and do not need MOTD rules in `application.css`.

## 5. Verification

- [x] 5.1 Run focused applib tests and builds for the new public value, SPI, package export, and module metadata.
- [x] 5.2 Run focused core configuration, Wicket UI, and Wicket UI-test builds and resolve compilation, markup, dependency-version, formatting, and inspection failures.
- [x] 5.3 Exercise the feature in a running Wicket application with active, inactive, absent, long-title, formatted-detail, history-enabled, and narrow-width cases, including opening, dismissing, and reopening the dialog.
- [x] 5.4 Confirm that all behavior from the three maintenance commits is represented in the `main` implementation or regression tests and that unrelated user changes remain untouched.
- [x] 5.5 Validate the completed OpenSpec change and confirm every normative scenario has implementation or automated/manual verification coverage.
