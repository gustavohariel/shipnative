# ShipNative

ShipNative is Shopify's Reflex architecture as a working example you can start an app from.

With Reflex, Shopify builds two native apps, SwiftUI on iOS and Jetpack Compose on Android, with
no shared code. The apps share one behavior test suite instead, and a command-line program lets
an AI agent run and test each app without a simulator. Shopify describes the approach in
[Reflex](https://shopify.engineering/reflex), which links their code samples. The design is theirs.
ShipNative is not affiliated with Shopify.

Shopify did not release Reflex as code you can install. ShipNative fills that gap with a small
example app built the same way and the steps an agent follows to copy it. It is not a framework or
a package.

## Let your agent start an app

Paste this into your coding agent, with your own name and bundle id:

```
Start a new native app from ShipNative (https://github.com/gustavohariel/shipnative): clone it and
follow the "Start an app" section of its README. Name it Todo, bundle id com.me.todo.
```

Add "I don't want Android" for an iOS-only app. You need macOS with Xcode, a JDK (17 or newer),
[Bun](https://bun.sh), [XcodeGen](https://github.com/yonaskolb/XcodeGen) and the Android SDK
(`ANDROID_HOME`).

## How it works

Each platform keeps everything that is not UI in a Core module. Two hosts construct that Core: the
mobile app and a command-line program. The command-line program prints the current screen's state
and actions, and runs an action by name.

```
> ls
InventoryList
  state   {"products": [...], "sort": "name", "status": "loaded"}
  actions Reload, SelectProduct {id}, ToggleSort, AddProduct, goBack, selectTab {tab}, dismiss, openLink {url}
> do SelectProduct {"id": "1"}
```

The behavior tests use the same two commands, so one test file checks the Swift app and the Kotlin
app. Every network response comes from a fixture file, and a request with no fixture fails the test.

## What is here

- [`example/`](example) is the app: sign in, two tabs, a list and a detail screen, a sheet, and deep
  links. [`example/AGENTS.md`](example/AGENTS.md) explains how it is built and how to add a screen.
- [`evals/`](evals) checks that a small model can follow the steps below and produce an app that
  passes.

## Run the example

```bash
cd example
bun run check                                      # unit tests, behavior tests on both platforms, both app builds
bun run cli ios --fixtures Inventory.stockCount2   # drive the app from a terminal
```

## Start an app

These steps are written for the agent. Ask for the app's name and bundle id if you were not given
them. Then:

1. Copy `example/` to the new app's folder. Copy tracked files only (`git archive HEAD example | tar -x`
   or `rsync -a --filter=':- .gitignore'`, which skips what `.gitignore` ignores), so no build output
   comes along.
2. Rename the app. `Inventory` is both the app's name and the name of its sample screens. Rename the
   app-level names and leave the screens (`InventoryList`, `InventoryDetail`, `NewProduct`,
   `SignIn`, `Settings`), the fixtures and the journeys as they are:
   - Swift: the package name in `ios/Package.swift`; the modules and folders `InventoryCore`,
     `InventoryCLI` and their test targets; the root class `InventoryCore`; `InventoryMobile` and
     `CFBundleDisplayName` in `ios/App/project.yml`. `PRODUCT_BUNDLE_IDENTIFIER` in the same file
     becomes the bundle id itself.
   - Kotlin: every package moves under the bundle id, folders and `package`/`import` lines both.
     With bundle id `com.me.todo`: `dev.shipnative.inventory.core` becomes `com.me.todo.core` (the
     same for `.cli` and `.mobile`), and `dev.shipnative.introspection` becomes
     `com.me.todo.introspection`. Also the root class `InventoryCore`, `rootProject.name`,
     `namespace`, `applicationId` (the bundle id itself), the app label, and the CLI's name in
     `android/cli/build.gradle.kts`.
   - `package.json` (`name`, and the names inside the scripts) and the CLI paths in `journeys/sdk.ts`.
   - The deep link scheme `inventory://` stays, like the sample screens. Rename it when the app gets
     its own links.
   - Nothing named `dev.shipnative` or `Inventory{Core,CLI,Mobile}` should remain. Do not edit the files
     inside `IntrospectionKit` at all, comments included. In `:introspection`, change the package
     lines and nothing else.
3. If the user does not want Android, delete `android/` and remove the Android parts of the
   `package.json` scripts, `journeys/sdk.ts`, `scripts/check-core-imports.ts` and the Java step of
   `.github/workflows/check.yml`. Otherwise keep both.
4. Run `bun install` if the app has dependencies, then `bun run check`. It must pass before you
   report the app as created. Do not weaken a check to get there.
5. `git init` and commit.

The new app is a working copy of the example under its own name. Build the app's real screens next
to the Inventory sample, following `AGENTS.md`, and delete the sample when it is no longer needed.

## License

[MIT](LICENSE). The architecture is Shopify's. The code here is written for ShipNative.
