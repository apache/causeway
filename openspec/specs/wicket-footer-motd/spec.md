# Wicket footer message of the day

## Purpose

Define how applications schedule a message and how the Wicket footer displays its title and trusted HTML details alongside existing controls.

## Requirements

### Requirement: Application-provided message of the day
The framework SHALL expose an applib SPI through which an application can supply at most one candidate message of the day.
The message SHALL contain a plain-text title, trusted HTML detail, a display start instant, and a positive display duration.

#### Scenario: No provider is registered
- **WHEN** no `MessageOfTheDayProvider` is registered
- **THEN** the framework treats the candidate message as absent

#### Scenario: Provider supplies no message
- **WHEN** the registered provider returns an empty optional
- **THEN** the framework treats the candidate message as absent

#### Scenario: Valid message is supplied
- **WHEN** the provider returns a message with non-null title, detail HTML, display start, and positive duration
- **THEN** the framework accepts the message as the candidate for activity evaluation

#### Scenario: Required input is null
- **WHEN** a message is constructed with a null title, detail HTML, display start, or display duration
- **THEN** construction fails immediately

#### Scenario: Non-positive duration is supplied
- **WHEN** a message is constructed with a zero or negative display duration
- **THEN** construction fails with an argument error

#### Scenario: Derived end is outside the instant range
- **WHEN** display start plus display duration cannot be represented as an `Instant`
- **THEN** construction fails with an argument error

### Requirement: Scheduled message activity
The framework SHALL derive the display end by adding the positive display duration to the display start.
The framework SHALL define activity using the half-open interval from display start, inclusive, to the derived display end, exclusive.

#### Scenario: Before the display start
- **WHEN** the current framework-clock instant is before the message display start
- **THEN** the message is inactive

#### Scenario: At the display start
- **WHEN** the current framework-clock instant equals the message display start
- **THEN** the message is active

#### Scenario: During the display duration
- **WHEN** the current framework-clock instant is after the display start and before the derived display end
- **THEN** the message is active

#### Scenario: At the derived display end
- **WHEN** the current framework-clock instant equals the derived display end
- **THEN** the message is inactive

### Requirement: Render-time message refresh
The Wicket footer SHALL resolve the provider candidate and evaluate its activity through `ClockService` during each component render.
The Wicket footer SHALL NOT require browser polling or a browser timer to refresh MOTD state.

#### Scenario: Candidate changes between renders
- **WHEN** the provider returns a different candidate before a subsequent render of the same page instance
- **THEN** the subsequent render reflects the new candidate and its current activity

#### Scenario: Message expires between renders
- **WHEN** a previously active message reaches its display end before a subsequent render
- **THEN** the subsequent render hides the message

#### Scenario: Page remains idle across a schedule boundary
- **WHEN** no request causes the page to render while a message starts or expires
- **THEN** the existing browser display is permitted to remain unchanged until the next render

### Requirement: Highlighted MOTD title banner
The Wicket footer SHALL render an active message title as escaped text in a keyboard-accessible Ajax control.
The control SHALL appear as a compact danger-red banner with white lettering, surrounding margin, and rounded corners.
The banner SHALL use component-scoped styling and SHALL NOT require rules in an application's `application.css`.

#### Scenario: Active message is rendered
- **WHEN** the provider supplies a message active at the current framework-clock instant
- **THEN** the footer displays its title in the highlighted banner

#### Scenario: Title contains markup characters
- **WHEN** an active message title contains HTML markup characters
- **THEN** the footer displays those characters as escaped plain text

#### Scenario: Title exceeds the available footer width
- **WHEN** an active message title is wider than the available footer space
- **THEN** the title remains on one line and is truncated with an ellipsis without displacing the other footer controls

#### Scenario: No active message exists
- **WHEN** the provider is absent, returns empty, or supplies an inactive message
- **THEN** no highlighted MOTD banner is displayed

### Requirement: Stable footer alignment without an MOTD
The Wicket footer SHALL preserve a flexible spacer independently of the visibility of the MOTD panel.
Credits, application version, warning indicator, and theme controls SHALL remain right-aligned when no MOTD is active.

#### Scenario: Footer renders without an active message
- **WHEN** no active message is available and the footer is displayed
- **THEN** the non-MOTD footer controls remain aligned at the right-hand side

#### Scenario: Footer renders with an active message
- **WHEN** an active message is available and the footer is displayed
- **THEN** the MOTD occupies the flexible space before the right-aligned footer controls

### Requirement: MOTD detail dialog
Activating the MOTD title SHALL open a Bootstrap-based dialog with the escaped message title in its header and the trusted detail HTML in its body.
The dialog SHALL render above its backdrop and SHALL be dismissible through its visible close control and configured keyboard behavior.

#### Scenario: User opens the active message
- **WHEN** the user activates the active MOTD title
- **THEN** a dialog opens with the same title and the message detail body

#### Scenario: Detail contains HTML formatting and links
- **WHEN** the trusted detail contains HTML formatting or links
- **THEN** the dialog renders that HTML without escaping it

#### Scenario: Dialog is above the backdrop
- **WHEN** the detail dialog is open from the fixed footer
- **THEN** the dialog and its controls are above the backdrop and remain interactive

#### Scenario: User dismisses the dialog
- **WHEN** the user activates the dialog close control or the configured keyboard dismissal
- **THEN** the dialog and backdrop close and normal page interaction resumes

#### Scenario: User reopens the dialog
- **WHEN** the user activates the same MOTD title after dismissing its dialog
- **THEN** the dialog opens again with its title and detail body intact

### Requirement: Footer history dropdown defaults to hidden
The existing `causeway.viewer.wicket.bookmarked-pages.show-drop-down-on-footer` property SHALL remain available and SHALL default to `false`.
Setting the property to `true` SHALL display the existing footer history dropdown.

#### Scenario: Property is not configured
- **WHEN** an application does not configure `show-drop-down-on-footer`
- **THEN** the footer history dropdown is hidden

#### Scenario: Property is explicitly enabled
- **WHEN** an application configures `show-drop-down-on-footer=true`
- **THEN** the footer history dropdown is displayed

### Requirement: MOTD and history coexistence
The Wicket footer SHALL support the history dropdown and active MOTD at the same time without removing or replacing either control.

#### Scenario: Both features are active
- **WHEN** `show-drop-down-on-footer=true` and the provider supplies an active message
- **THEN** the footer displays both the history dropdown and the highlighted MOTD title

#### Scenario: Both features share constrained width
- **WHEN** the history dropdown and active MOTD are displayed in a constrained footer width
- **THEN** the MOTD title truncates as needed while the history and right-aligned footer controls remain available

### Requirement: Trusted HTML security boundary
The applib API and Wicket documentation SHALL identify MOTD detail HTML as trusted, unsanitized application content.
The Wicket viewer SHALL NOT treat the MOTD SPI as a safe channel for untrusted end-user HTML.

#### Scenario: Application supplies trusted detail HTML
- **WHEN** an application-authored provider returns trusted detail HTML
- **THEN** the Wicket dialog renders that HTML as supplied

#### Scenario: Developer reviews the API contract
- **WHEN** a developer reads the MOTD API or Wicket viewer documentation
- **THEN** the documentation clearly states that detail HTML is not sanitized and must be trusted
