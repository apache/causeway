# Independent review of port-wicket-motd-to-main

The baseline is `62fe460da91`, the parent of proposal `f0ecdc8e5d0`.
I reviewed implementations `33122d9738c` and `b2f22d26555` at revision `f7cce06400d`, including the manual test plan and excluding unrelated changes on main.
There were no additional local edits.

## Regressions introduced by this change

No findings.
The history dropdown default changed intentionally in `core/config/src/main/java/org/apache/causeway/core/config/CausewayConfiguration.java:3323`.
Explicit opt-in still selects the breadcrumb panel at `viewers/wicket/ui/src/main/java/org/apache/causeway/viewer/wicket/ui/components/footer/FooterPanel.java:135`.

## Pre-existing defects

No findings in scope.

## Verification and open questions

No unmet requirements identified.
I checked the value and interval validation, provider lookup on render, title escaping, trusted detail rendering, modal setup, footer layout, migration guidance and MT-1 through MT-5 against the nine requirements.
Strict OpenSpec change validation and Git whitespace checks passed.
The coordinator’s scoped Maven verify log showed all six MessageOfTheDayTest and thirteen MessageOfTheDayPanelTest cases passing.

I did not exercise a live browser.
The Wicket test at `viewers/wicket/ui-test/src/test/java/org/apache/causeway/viewer/wicket/ui/components/footer/MessageOfTheDayPanelTest.java:100` uses separate active and expired panels.
Same-page refresh, visual truncation with history, backdrop stacking, keyboard dismissal and reopening after dismissal remain unverified in a running application during this review.
