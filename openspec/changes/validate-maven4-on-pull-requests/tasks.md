## 1. Restore reactor compatibility

- [ ] 1.1 Remove the two redundant Wicket tester declarations and preserve test scope and version management.
- [ ] 1.2 Compare both Maven versions against the failing and corrected reactor and exercise the Wicket UI tests.

## 2. Verify pull requests with both Maven versions

- [ ] 2.1 Validate the full reactor with Maven 4 in the Java pull request job and use Maven 3 for its full build.
- [ ] 2.2 Check workflow selection for both events and the JavaScript leg, including validation failure propagation and the main Mockito download.
