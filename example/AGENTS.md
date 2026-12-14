# How this app is built

Two native apps, SwiftUI on iOS and Jetpack Compose on Android, with no shared code. One behavior
test suite runs against both. The architecture is Shopify's
[Reflex](https://shopify.engineering/reflex): share the test, not the code.

The Inventory, NewProduct and Settings screens are a working sample of the pattern. Copy their shape
for new screens, and delete them when the app has its own. The root, the session, `SignIn`, `Home`
and the three navigators are the app's frame: change them to fit, don't delete them.

## Layout

```
ios/
  Sources/IntrospectionKit/   the node contract and the ls/do session. No dependencies.
  Sources/InventoryCore/      everything that isn't UI. Foundation and Observation only.
  Sources/InventoryCLI/       builds Core with fixtures and in-memory storage; NDJSON on stdin/stdout
  App/                        SwiftUI views, UserDefaults, the Keychain, URLSession, the debug socket server
android/
  introspection/  core/  cli/  app/     the same four, in Kotlin
journeys/         the behavior tests (Bun), the test SDK, and the CLI front-end
fixtures/         named JSON files: canned HTTP responses, initial storage and secrets
```

Core never imports the app, UIKit, SwiftUI or `android.*`. It declares protocols for what it needs
from the platform (`HTTPTransport`, `Storage`, `SecretStorage`) and receives them through its
constructor as `transport`, `storage` and `secrets`. `secrets` is the same key-value shape, kept where
the device encrypts it: the Keychain on iOS, an AES-GCM file under an Android Keystore key. The app
and the CLI are two hosts that construct the same Core. `bun run check:core` enforces the imports.

## A screen

Every screen is a ViewModel with the same shape:

- `State`: everything the screen shows.
- `Action`: everything a view (or the CLI) can ask for. Sent with `send(action:)`.
- `Message`: internal. Wraps an action as `viewAction`, and carries results back from services.
- `update(state, message)`: the only place state changes.
- Services are protocols passed through the constructor.

A view reads `state` and calls `send(action:)`. It never calls another method and never writes state.

## Navigation and the session

Navigation is state too. A navigator holds the routes on screen, and pushing a screen is a message
to it, so the whole app can be walked without creating a view. The objects form one tree:

```
InventoryCore                   the root: owns the HTTP client, storage, secrets and the session
├─ signed out → SignIn
└─ signed in  → ModalNavigator         the presented routes
     ├─ a modal is up → NewProduct
     └─ otherwise     → TabNavigator   the tabs and the selected one
          ├─ inventory → StackNavigator → InventoryList, InventoryDetail
          └─ settings  → StackNavigator → Settings
```

- The session is one value, `signedOut` or `signedIn(token, email)`. The root reads it from
  `secrets` at launch and writes it on sign in and sign out. Never put a token in `storage`. Signing out drops the signed-in tree.
- `Home` builds the signed-in tree and wires its screens together. A screen never reaches another
  screen: it is given a closure (`openProduct`, `signOut`), and `Home` or the root decides what it does.
  A screen's result can arrive after its tree is gone (a save that returns after sign out), so the
  closures never keep `Home` alive and do nothing once it is: iOS captures it `weak`, and on Android
  the root closes it. A screen that closes itself names its own route (`dismiss(route)`), never the top one.
- Each tab has its own stack, so switching tabs and back shows the same screen.
- Deep links enter at the root. `DeepLink` parses the URL (`inventory://products/1`,
  `inventory://settings`) and `Home.follow` turns it into navigator messages. A link opened while
  signed out is followed after sign in. The app passes links from the OS to the same entry point.

## Introspection

Each ViewModel and navigator has a node: `name`, `state` as JSON, `actions`, and an optional `child`.
On iOS it is an extension in `<Name>+Introspection.swift`. On Android it is a class,
`<Name>IntrospectionNode`, next to the ViewModel. Views never call these: only the CLI and the
debug server read them, so a release build does not use them.

Three rules:

1. If a user can see it, it's in `state`. If a user can do it, it's in `actions`.
2. A node lists every action every time, with no conditionals. Whether an action does anything is
   decided in `update`.
3. An action only calls `send(action:)`.

The CLI focuses the deepest node, found by following `child` from the root. Containers lend actions
to the screen below them: the stack lends `goBack`, the tabs `selectTab`, the modal navigator
`dismiss`, and the root `openLink`. Only ancestors lend, so while a modal is up `selectTab` and
`goBack` are refused, as they would be for a user. A refusal lists what is available.

## Working on it

Build the screen in Core first, on both platforms, and drive it from the terminal. Write the views
after the journeys pass.

```
bun run cli ios --fixtures Inventory.stockCount2     # or: android
> ls
InventoryList
  state   {"products": [...], "sort": "name", "status": "loaded"}
  actions Reload, SelectProduct {id}, ToggleSort, AddProduct, goBack, selectTab {tab}, dismiss, openLink {url}
> do SelectProduct {"id":"1"}
> do openLink {"url":"inventory://settings"}
```

It reads piped input too: `printf 'ls\n' | bun run cli ios --fixtures Inventory.stockCount2`.
With `--port 8765` it drives a running debug build instead (Android: `adb forward tcp:8765 tcp:8765`
first). The socket server is compiled out of release builds.

| Command | What it does |
|---|---|
| `bun run journeys` | builds both CLIs, runs every journey on iOS, then on Android |
| `PLATFORM=ios bun test ./journeys` | one platform, after `bun run build:cli` |
| `bun run test:unit` | the few unit tests, both platforms |
| `bun run check` | everything: Core imports, unit tests, journeys, both app builds |

A change is done when `bun run check` passes. A journey that passes on one platform only is a
failure. `.github/workflows/check.yml` runs the same command on every pull request.

Needs: Xcode, a JDK (17 or newer), Bun, XcodeGen, and the Android SDK (`ANDROID_HOME`).

## Journeys

`journeys/*.test.ts`, one file per screen or flow. A test is a transcript of what a user did and saw:

```ts
await using session = createBehaviorSession({ fixtures: [fixture("Inventory.stockCount2")] });
await session.precondition("InventoryList");
await session.do({
  action: "SelectProduct",
  payload: { id: "1" },
  expectation: ({ name, state }) => expect(name).toBe("InventoryDetail"),
});
```

`precondition` waits until the focused node has that name. `do` runs an action and polls until the
expectation passes. Both give up after two seconds and report the last state seen. Never sleep.

- Name a test for what the user gets: `given save fails, the quantity stays unsaved`.
- Fold the steps of one journey into one test. Write a separate test only when the fixtures differ.
- Assert on something the action changed. An expectation that was already true proves nothing.
- Unit tests are for primitives (the base ViewModel, the session, the fixture matcher) and for timing a
  journey cannot control: `HeldTransport` holds each request until the test answers it. Behavior goes
  in journeys.

## Fixtures

`fixtures/<Screen>.<case>.json`. A fixture supplies what would come from outside the process:

```json
{
  "http": {
    "GET /products": { "status": 200, "body": [] },
    "PUT /products/1": {
      "request": { "headers": { "Authorization": "Bearer token-ana" }, "body": { "stockCount": 40 } },
      "status": 204
    }
  },
  "storage": { "inventory.sort": "stock" },
  "secrets": { "session.token": "token-ana", "session.email": "ana@example.com" }
}
```

A list of responses for one request is served in order (see `Inventory.listFailsOnce`). Several
fixtures can be passed; later ones override earlier ones. A response with a `request` is served only
to a request that carries those headers (names in any case; others may be present) and a body equal
to that JSON. Use it wherever what the app sends matters: a token, a saved value, a form.

Tests never reach the network: a real HTTP request, or a request with no matching canned response,
fails the test even if the app handled the error. The CLI's stderr names what differed. Simulate an
edge case with a different fixture, never with a mock.

A fixture that should start signed in puts `session.token` and `session.email` in `secrets`. Without
them the app starts on `SignIn`.

With no API base URL set, debug builds serve a bundled fixture that starts signed out and accepts
any credentials, so the app runs in a simulator without a backend. Its responses are canned, so a
saved or new product does not show in the list there. To use the real transports, set `INVENTORY_API_BASE_URL` in
`ios/App/project.yml` and the `inventoryApiBaseUrl` Gradle property.
