# Independent review of upgrade-wicket-session-handling

The baseline is `40a00521ec4`, the parent of proposal `a8c841f599c`.
I reviewed the changes through `c5641efe09c`, including the BOM, viewer, tests and OpenSpec artifacts.
I refreshed this review through `8c8ca2810e9`, checking the concurrency test and MT-5 added after `56fe19b2ec2` for PR #4031.
There were no additional tracked or untracked changes at the start of either review.

## Regressions introduced by this change

No findings.

I traced context priming and validation through `viewers/wicket/viewer/src/main/java/org/apache/causeway/viewer/wicket/viewer/integration/SessionAuthenticator.java:41-55` and the session class in the same directory.
The viewer validates each request, keeps the same ID for a continuing authentication, and requires a new sign-in when the principal or authentication source changes.
The invalidation callback no longer attempts sign-in.

The follow-up resolves the missing coverage of the interval between priming and validating a context.
At `viewers/wicket/viewer/src/test/java/org/apache/causeway/viewer/wicket/viewer/integration/SessionAuthenticatorConcurrencyTest.java:57-115`, Alice pauses after the synchronized setter returns while Bob attempts to prime the same Wicket session.
The test waits for lock contention or completion before resuming Alice and checks both returned identities.
This exercises the outer lock in `SessionAuthenticator.java:47-51` directly.
The earlier HTTP overlap test starts its second request after validation and covers a different interval.

## Pre-existing defects

### P3 Clarify the session identifier used for log correlation

At `viewers/wicket/viewer/src/main/java/org/apache/causeway/viewer/wicket/viewer/integration/AuthenticatedWebSessionForCauseway.java:141-145,168-175,302-305`, credential authentication logs a successful login and caches the ID of an already bound anonymous session.
Wicket renews the ID after the authentication callback returns.
Subsequent calls to the getter keep returning the previous ID, so a subscriber cannot correlate the stored HTTP ID with requests using the renewed session.

The same sequence exists at baseline lines 132–136, 159–166 and 293–296, and the credential overload renews the ID in both Wicket versions.
The change preserves the session GUID correlation exercised by `viewers/wicket/viewer/src/test/java/org/apache/causeway/viewer/wicket/viewer/integration/WicketSessionContinuityTest.java:187-195`.
This issue does not prevent the new session continuity scenarios from passing.

In a follow-up, document the lifetime of the correlation identifier and use the session GUID for cross-event matching.
Test the identifier contract across credential sign-in and reauthentication without exposing active session cookies in logs.

## Verification and open questions

I checked the active requirements against the current sign-in destination spec, its archived design, both versions of Wicket's sign-in methods, the Causeway request lifecycle and the new servlet fixture.
I ran strict OpenSpec validation and Git whitespace checks for the commit range, working tree and index.
All passed.

I inspected the implementation run's local logs.
The overlap fixture passed on 11.0.0 and observed an anonymous parallel request on uncorrected 11.1.0.
The initial scoped Maven verification passed, including eight session tests and six original-destination tests.
The follow-up focused test and scoped verification both passed, including the new concurrency test.
I compared the isolated viewer source tree against the reviewed source and confirmed the only difference was removal of the outer session lock.
The isolated test failed as expected at line 83, where Alice’s request returned Bob’s identity.
This confirms that the regression test detects the missing lock even with synchronization retained in the session methods.
The Hello World startup log confirms Wicket 11.1.0.
I did not independently rerun Maven or the browser checks.
The external sign-in checks used a test filter, so behaviour with a live identity provider remains unverified.
