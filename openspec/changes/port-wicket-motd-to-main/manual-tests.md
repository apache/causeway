# Wicket footer message checks

Use JDK 21 and run `mvn -pl api/applib,core/config,viewers/wicket/ui,viewers/wicket/ui-test -am -Dtest=MessageOfTheDayTest,MessageOfTheDayPanelTest -Dsurefire.failIfNoSpecifiedTests=false test`.
For browser checks use a local Wicket application with a signed-in user and a controllable ClockService.
Use the provider from the Wicket message-of-the-day guide with title `Update <A>`, detail `<strong>Scheduled</strong> <a href="/">Home</a>`, start `2027-01-02T12:00:00Z` and duration ten minutes.
Browser expectations remain *unverified* in this archive pass.
Remove the temporary provider and configuration and reset the clock after testing.

## MT-1 Application-provided message and scheduled activity

**Given** the constructor inputs in MessageOfTheDayTest.

**When** running MessageOfTheDayTest with valid, null, non-positive duration and overflowing end cases.

**Then** invalid inputs fail immediately and only instants from the fixture start inclusive to its derived end exclusive are active.

Result:

## MT-2 Stable footer alignment and history default

**Given** no provider and no footer history setting.

**When** loading a page and repeating with a provider returning `Optional.empty()`.

**Then** no banner or history dropdown appears and the version, credits and remaining controls stay right-aligned.

Result:

## MT-3 Render-time message refresh

**Given** the example provider at 11:59 UTC on the start date.

**When** advancing to noon, rendering the same page, changing the title to `Update B`, rendering again and advancing to 12:10 before a final render.

**Then** the banner is initially absent, shows each successive title on render and disappears on the final render without requiring idle page updates.

Result:

## MT-4 Highlighted banner, detail dialog and trusted HTML boundary

**Given** the example provider at noon and unchanged application CSS.

**When** activating the rounded red banner by keyboard, closing the dialog, reopening it and pressing Escape with keyboard dismissal enabled.

**Then** the white banner text and dialog heading show literal `Update <A>`, the bold detail and link work above the backdrop and both dismissals restore page interaction.

**Then** the SPI and viewer guide warn that detail HTML is trusted and unsanitized.

Result:

## MT-5 MOTD and history coexistence

**Given** an active title of 200 letters and `causeway.viewer.wicket.bookmarked-pages.show-drop-down-on-footer=true`.

**When** visiting a bookmarkable page and narrowing the browser to 800 pixels.

**Then** the title truncates on one line with an ellipsis and history and right-hand controls remain usable.

Result:
