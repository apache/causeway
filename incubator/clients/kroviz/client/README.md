# kroviz :client

Platform-independent core of the Kroviz client: view models, the decoders
from the RESTful Objects transfer objects, and the `RestfulClient` facade
that a front end builds its views on.

The module is Kotlin Multiplatform (`js` + `jvm`), so the same code runs
in the browser (KVision) and on the JVM (Vaadin).

## Layout

| Path | Contents |
|---|---|
| `org.apache.causeway.client.kroviz.client.RestfulClient` | The facade: `home()`, `menubars()`, `login()`, `object()`, `collection()`, `actionArguments()`, `invoke()` |
| `...client.transport.Transport` | Abstract (synchronous) HTTP transport; implementations are provided by the front ends |
| `...client.vm` | View models: `ObjectVM`, `PropertyVM`, `ActionVM`, `ArgumentVM`, `CollectionVM`, `ActionResultVM` |
| `...client.vm.ObjectDecoder` | Decoders from the `:model` transfer objects into the view models |

## View models

The view models are *rendering* models; they are intentionally decoupled
from the wire transfer objects so that a front end never has to know the
shape of the RESTful Objects API:

- `ObjectVM` – an object: title, domain type, properties, collections,
  actions.
- `ActionVM` – an action with a `detailsUrl` (to lazily fetch its
  arguments) and an `invokeUrl` (to invoke it).
- `CollectionVM` – a collection with its (lazily fetched) `items`.
- `ActionResultVM` – the result of an action: an object, a scalar, a list
  or void.

## Decoders

`ObjectDecoder.decodeObject(...)` turns a `to.Object` into an
`ObjectVM`; the optional `fetch` lambda is called for the *items* of
collections, so that a list of links can be turned into a list of
described objects without changing the decoder's API.

## RestfulClient

```kotlin
val client = RestfulClient(transport)

val home = client.home()                 // who am I
val object = client.object(".../objects/demo.Primitives/...")
val collection = client.collection(".../collections/demo.Primitives/AR/.../shorts", fetch = { client.object(it) })
val arguments = client.actionArguments(object.actions[0].detailsUrl)
val result = client.invoke(object.actions[0].invokeUrl, """{"value": 42}""")
```

Errors of the backend are surfaced as `RestfulClientException` carrying
the HTTP status code and the message of the backend's `HttpError`
payload (401 means: not authenticated).

## Transports

The KVision client keeps its own XMLHttpRequest based transport in
`:kvision` for now; the `:vaadin` module provides a `java.net.http`
based `Transport` for the JVM.  Any front end can plug in its own
implementation.

## Tests

The tests of the `jvm` target replay the recorded responses of
`org.apache.causeway.snapshots` (`PRIMITIVES`, `OBJECT_COLLECTION`,
`RESTFUL`, ...) through a fixture transport; the JS target of this
module has no tests yet.