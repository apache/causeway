# CAUSEWAY-4085 manual checks

## Setup

Use Java 21, Maven and a browser with developer tools.
From the Causeway root run the following checks for the viewer and its UI tests.

```sh
mvn -pl viewers/wicket/viewer,viewers/wicket/ui-test -am verify
mvn -pl starters,mavendeps/webapp,security/simple,persistence/jpa/eclipselink,testing/h2console/ui,viewers/wicket/applib -am -DskipTests install
```

Build a disposable copy of the v4 Hello World JPA application with parent version `4.0.0-SNAPSHOT`.
From that copy run `mvn package` and `java -jar target/helloworld-jpa-4.0.0-SNAPSHOT-exec.jar --server.address=127.0.0.1 --server.port=18485`.
Open [the local viewer](http://127.0.0.1:18485/wicket/) with a fresh browser profile.
Use the demo account `sven` with password `pass` and the in-memory H2 database.
Compare cookie changes locally without saving cookie values in results.
For transparent authentication use a test provider that supplies a fresh external context for the same user and roles on each request.

The implementation run used Chrome and a local test filter providing an external interaction context for sven with admin and authorized-user roles.
The filter also allowed shortening the current HTTP session timeout to two seconds for MT-4.
A live identity provider remains *unverified*.
Stop the disposable app and close the profile after testing to remove the test sessions and data.

## MT-1 Routine requests preserve an authenticated session

Covers the session correction and Wicket upgrade.

**Given** a signed-in user who has created an object named `Continuity` and saved its object URL.

**When** the user invokes List All and sends two concurrent copies of the same read-only Wicket Ajax GET from the network panel, then revisits the saved URL.

**Then** both responses contain Wicket Ajax responses without a sign-in redirect, the session ID stays stable and the saved object opens.

The automated test `overlappingRequestsRetainTheAuthenticatedUser` holds the first response before its headers to guarantee overlap.

Result:

## MT-2 Authentication establishes a protected session

Covers the session correction and Wicket upgrade.

**Given** a bound anonymous session and the saved URL from MT-1.

**When** the user signs in, signs out and then opens the URL with transparent authentication enabled, followed by a reload.

**Then** a bound anonymous ID changes on authentication, the protected object opens directly and the reload preserves the authenticated ID.

Result:

## MT-3 Authentication establishes a protected session on identity change

Covers identity changes and explicit credential sign-in after the upgrade.

**Given** the embedded Tomcat fixture with users alice and bob.

**When** running the following command from the Causeway root.

```sh
mvn -pl viewers/wicket/viewer -am -Dtest=WicketSessionContinuityTest -Dsurefire.failIfNoSpecifiedTests=false test
```

**Then** repeat credential login, a changed principal and a changed authentication source renew the ID and the superseded cookies cannot resume the authenticated session.
Equivalent external contexts preserve the ID.
These transitions were verified in the fixture and remain *unverified* with a live external provider.

Result:

## MT-4 Invalid authentication cannot resume an interaction

Covers validation, session termination and logging.

**Given** the saved object URL with transparent authentication disabled.

**When** the user signs out and revisits the URL, then signs in again, waits beyond the configured idle timeout without further requests and revisits the URL.

**Then** both visits require sign-in.
The MT-3 fixture also verifies that rejecting a cached context prevents an interaction and that logout and container expiry produce the corresponding subscriber events.

Result:

## MT-5 Concurrent external requests retain their own identities

Covers session continuity during a change of principal and [the concurrency review comment](https://github.com/apache/causeway/pull/4031#discussion_r5121511428).

**Given** two requests with distinct external identities, alice and bob, sharing a Wicket session in the test fixture.

**When** the following check runs, it pauses the first request after storing Alice's context and lets the second try to store Bob's context before Alice completes validation.

```sh
mvn -pl viewers/wicket/viewer -am -Dtest=SessionAuthenticatorConcurrencyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

**Then** Alice's request returns alice and Bob's request returns bob.
The fixture exercises the session authenticator on separate threads without a browser or database.
This interleaving remains *unverified* with a live external provider.

Result:
