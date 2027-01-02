## Why

[CAUSEWAY-4096](https://issues.apache.org/jira/browse/CAUSEWAY-4096) makes local SecMan username and password authentication available to Spring Security applications independently of the Web Components viewer.
Moving the shared bridge before 4.0.0-M3 gives consumers a stable extension coordinate and keeps authentication maintenance in one repository.

## What Changes

- Add `org.apache.causeway.extensions:causeway-extensions-secman-authentication-spring` to the framework reactor and BOM as an explicitly imported SecMan extension.
- Move credential lookup, authentication, principal conversion and their tests from the [shared viewer module](https://github.com/apache/causeway-viewer-webcomponents/tree/c081e904/security-secman).
- **BREAKING** Remove `org.apache.causeway.viewer:causeway-viewer-webcomponents-security-secman` and document the replacement dependency, configuration import and bean names for direct snapshot users.
- Switch both existing host integrations to the extension while keeping their public entry points and browser policies intact.
- Align the framework and viewer pins, verification inventories, guides and specification ownership.

## Capabilities

### New Capabilities

- `secman-spring-form-authentication-bridge` defines opt-in local authentication, protected credentials, Causeway identity and compatibility with the two existing consumers.

### Modified Capabilities

None in the framework.
The viewer retains the HTMX and Vue contracts and transfers its shared authentication requirements to the extension.

## Impact

The change spans Apache Causeway and apache/causeway-viewer-webcomponents.
The framework must build the extension without viewer sources.
Applications continue to select SecMan persistence and password encoding.
Renaming or relocating the two viewer integrations and wider [M3 documentation work](../../../planned-changes/web-component-viewer/prepare-webcomponents-for-m3/proposal.md) remain separate.
