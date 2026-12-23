# kroviz :vaadin

The Vaadin based (server-side rendered) Kroviz client for Apache
Causeway: a Spring Boot + Vaadin Flow application that talks to the
RESTful Objects API of the backend over HTTP and renders it with
Vaadin components.

This is the first of the *additional* clients; the main client is still
the KVision one in `:kvision`.  Both share the platform independent
part in `:client` (view models, decoders, `RestfulClient`).

## Layout

| Path | Contents |
|---|---|
| `...vaadin.KrovizVaadinApplication` | The Spring Boot entry point; provides the `RestfulClient` bean |
| `...vaadin.client.RestfulClientVaadin` | The `java.net.http` based `Transport` of `:client` |
| `...vaadin.ui.BootstrapLayout` | The root layout (`@Route("")`): login form / navbar + menubar drawer + content |
| `...vaadin.ui.ObjectView` | Renders an `ObjectVM`: properties grid, collection grids, action buttons |
| `...vaadin.ui.ActionPromptDialog` | Prompts for the arguments of an action and invokes it |

The per-session `RestfulClient` is stored as a `VaadinSession`
attribute (`BootstrapLayout.CLIENT_ATTR`); `ObjectView.open(url)`
carries the object to display the same way.

## Run

The client runs on port **9000** (see
`src/main/resources/application.properties`) against a backend at
`http://localhost:8080/restful` by default.

```
CAUSEWAY_BASE_URL=http://localhost:8080/restful ./gradlew :vaadin:bootRun
```

The environment variable `CAUSEWAY_BASE_URL` wins over the
`causeway.baseUrl` property.  Log in with the user/password of the
backend (basic auth).

## Tests

The view components are tested against the recorded responses of
`org.apache.causeway.snapshots` served through an in-memory transport
(`FixtureRestfulClient`); `MockVaadinSession` supplies the session
attributes without a running UI.

```
./gradlew :vaadin:test
```

## Known limitations

- properties are rendered read-only; editing (`ActionEdit`) is not
  implemented yet
- collections are rendered as a single page; lazy loading / paging
  (`itemsOffset`) is not implemented yet
- action arguments are prompted as plain text fields
- `LoginView` is a simple form inside `BootstrapLayout`; there is no
  logout yet