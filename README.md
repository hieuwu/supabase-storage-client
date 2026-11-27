<div align="center">

# SupaBuckt

**Manage your Supabase Storage from your pocket.**

A production Kotlin Multiplatform app for browsing, uploading, downloading and organising
Supabase Storage buckets — shipping on the App Store and Google Play, built with one shared
Compose Multiplatform codebase.

[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.0-7F52FF.svg?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose Multiplatform](https://img.shields.io/badge/Compose%20Multiplatform-1.11.1-4285F4.svg)](https://www.jetbrains.com/lp/compose-multiplatform/)
[![Platforms](https://img.shields.io/badge/platforms-Android%20%7C%20iOS-lightgrey.svg)](#platform-support)

[**Website**](https://hieuwu.github.io/supabuckt-landing/) ·
[**App Store**](https://apps.apple.com/us/app/supabuckt-supabase-storage/id6759938222) ·
[**Google Play**](https://play.google.com/store/apps/details?id=com.hieuwu.supabasestorageclient) ·
[**Privacy**](https://hieuwu.github.io/supabuckt-landing/privacy-policy.html)

<a href="https://apps.apple.com/us/app/supabuckt-supabase-storage/id6759938222"><img src="https://hieuwu.github.io/supabuckt-landing/assets/app-store-download.svg" height="52" alt="Download on the App Store" /></a>
<a href="https://play.google.com/store/apps/details?id=com.hieuwu.supabasestorageclient"><img src="https://hieuwu.github.io/supabuckt-landing/assets/playstore-download.svg" height="52" alt="Get it on Google Play" /></a>

[![Made with Supabase](https://supabase.com/badge-made-with-supabase-dark.svg)](https://supabase.com)

<br /><br />

<img src="https://hieuwu.github.io/supabuckt-landing/assets/preview.png" width="880" alt="SupaBuckt preview" />

</div>

---

## Contents

- [Why](#why)
- [Features](#features)
- [Screenshots](#screenshots)
- [Tech stack](#tech-stack)
- [Architecture](#architecture)
- [Project structure](#project-structure)
- [Getting started](#getting-started)
- [Testing](#testing)
- [In-app purchases (RevenueCat)](#in-app-purchases-revenuecat)
- [Security model](#security-model)
- [Platform support](#platform-support)
- [Contributing](#contributing)
- [License](#license)

---

## Why

The Supabase dashboard is excellent on a desktop and painful on a phone. SupaBuckt is a
native, touch-first client for the part of it developers reach for most often: **Storage**.

It is also a complete, real-world reference for a shipped Kotlin Multiplatform app — one
that has to deal with the things sample projects skip: encrypted credential storage,
background transfers with resumable state, offline caching, per-project data isolation,
onboarding, theming, and subscriptions on two stores.

---

## Features

### Multi-project command center
Store and switch between multiple Supabase projects. Credentials are held in
platform-backed encrypted storage — Android Keystore-derived encryption on Android,
Keychain on iOS — and never leave the device. Switching projects swaps the active
Supabase client and re-scopes every cached row.

### Bucket explorer, list or grid
Browse buckets and nested folders in either layout. Create, update, empty and delete
buckets. Move and delete files. Create folders. Listings are mirrored into a local SQLDelight
cache on every successful fetch, so a dropped connection falls back to the last known state
instead of an error screen.

### Background uploads & downloads
`UploadManager` and `DownloadManager` run transfers off the UI, tracking per-item progress
and status in SQLite so a transfer survives navigation and process death. Cancel in flight,
resume, and choose a download destination per file or set a default path.

### Starred items
Pin buckets, folders or files for one-tap access. Stars are scoped per credential, so each
project keeps its own set.

### Search
Real-time search across buckets and file paths with typed results.

### File viewer
Inline image viewing with platform viewers for other types, plus a metadata inspector
(size, MIME type, timestamps) and one-tap public URL copy.

### Polished by default
Material 3, system-aware light/dark/auto theming, shimmer loading states, empty states,
a splash screen, and a three-slide onboarding flow that includes an explicit service-role-key
security warning.

---

## Screenshots

### iOS

| **Buckets · list** | **Buckets · grid** | **Browse files** |
|:---:|:---:|:---:|
| <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/ios/buckets-list.png" width="210" alt="Buckets · list" /> | <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/ios/buckets-grid.png" width="210" alt="Buckets · grid" /> | <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/ios/browse-list.png" width="210" alt="Browse files" /> |

| **File viewer** | **Credentials** | **Create bucket** |
|:---:|:---:|:---:|
| <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/ios/view-file.png" width="210" alt="File viewer" /> | <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/ios/add-more-credentials.png" width="210" alt="Credentials" /> | <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/ios/create-buckets.png" width="210" alt="Create bucket" /> |

| **Downloads** | **Starred · dark** | **Settings · dark** |
|:---:|:---:|:---:|
| <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/ios/downloads.png" width="210" alt="Downloads" /> | <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/ios/starred-quick-access-dark.png" width="210" alt="Starred · dark" /> | <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/ios/settings-dark.png" width="210" alt="Settings · dark" /> |

### Android

| **Buckets · list** | **Browse · grid** | **Files & folders** |
|:---:|:---:|:---:|
| <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/android/buckets-list.png" width="210" alt="Buckets · list" /> | <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/android/browse-grid-view.png" width="210" alt="Browse · grid" /> | <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/android/browse-files-folders-grid-list-view.png" width="210" alt="Files & folders" /> |

| **File viewer** | **Credentials** | **Create bucket** |
|:---:|:---:|:---:|
| <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/android/view-file.png" width="210" alt="File viewer" /> | <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/android/add-credentials.png" width="210" alt="Credentials" /> | <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/android/create-bucket.png" width="210" alt="Create bucket" /> |

| **Upload files** | **Downloads** | **Starred** |
|:---:|:---:|:---:|
| <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/android/upload-files.png" width="210" alt="Upload files" /> | <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/android/download-items.png" width="210" alt="Downloads" /> | <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/android/starred-for-quick-access.png" width="210" alt="Starred" /> |

| **Buckets · dark** | **Downloads · dark** | **Settings** |
|:---:|:---:|:---:|
| <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/android/buckets-dark.png" width="210" alt="Buckets · dark" /> | <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/android/downloads-dark.png" width="210" alt="Downloads · dark" /> | <img src="https://hieuwu.github.io/supabuckt-landing/assets/screenshots/android/settings.png" width="210" alt="Settings" /> |

---

## Tech stack

| Concern | Choice |
| --- | --- |
| Language | Kotlin 2.4.0 (Multiplatform) |
| UI | Compose Multiplatform 1.11.1, Material 3 |
| Architecture | Clean Architecture / ports & adapters, MVVM presentation |
| DI | Koin 4.2 (`koin-compose-viewmodel`) |
| Backend SDK | [supabase-kt](https://github.com/jan-tennert/supabase-kt) 3.6 — Storage, Postgrest, Auth |
| Networking | Ktor 3.5 (Android engine on Android, Darwin on iOS) |
| Local database | SQLDelight 2.3 |
| Key–value storage | multiplatform-settings 1.3, over EncryptedSharedPreferences (Android) / Keychain (iOS) |
| Navigation | Navigation Compose 2.9 |
| Images | Coil 3.5 (+ Ktor network fetcher) |
| File picking | FileKit 0.14 |
| Subscriptions | RevenueCat `purchases-kmp` 3.2 (+ RevenueCat UI paywall) |
| Build-time config | BuildKonfig 0.22 |
| Logging | Kermit 2.1 |
| Build | Gradle 8.14.3, AGP 8.11.2, version catalog, configuration cache |

---

## Architecture

Clean Architecture with an explicit ports-and-adapters boundary. The domain layer owns the
contracts; `data` supplies the adapters; `presentation` consumes use cases only. Nothing in
`domain` imports Supabase, SQLDelight, or Compose.

```mermaid
flowchart TB
    UI["Compose UI · ViewModels · UiState<br/>DRIVING ADAPTER"]

    subgraph CORE["DOMAIN CORE — pure Kotlin, no Supabase / SQLDelight / Compose imports"]
        direction LR
        UC["Use Cases<br/>40 interfaces + impls"]
        MODEL["Domain Models<br/>Bucket · StorageItem · Credential"]
        PORT["Ports<br/>8 repository interfaces"]
        UC --> MODEL
        UC --> PORT
    end

    subgraph ADAPTERS["DRIVEN ADAPTERS"]
        direction LR
        REMOTE["Supabase<br/>datasource"]
        LOCAL["SQLDelight<br/>datasource"]
        SEC["Keychain ·<br/>EncryptedSharedPreferences"]
    end

    UI -->|"calls use cases only"| CORE
    ADAPTERS -.->|"implement ports"| CORE

    classDef ui fill:#3ECF8E22,stroke:#3ECF8E,stroke-width:2px
    classDef core fill:#7F52FF22,stroke:#7F52FF,stroke-width:2px
    classDef adapter fill:#4285F422,stroke:#4285F4,stroke-width:2px
    class UI ui
    class UC,MODEL,PORT core
    class REMOTE,LOCAL,SEC adapter
```

Both arrows point **inward**. The UI depends on use case interfaces and nothing else; the
adapters depend on ports the domain declares. The domain itself depends on neither, so it
compiles with no knowledge that Supabase, SQLDelight or Compose exist — and is testable
without any of them.

**Decisions worth noting for anyone reading the source:**

- **Use cases are interface + impl pairs.** `GetBucketsUseCase` is an interface in
  `domain/usecase/`; `GetBucketsUseCaseImpl` lives in `domain/usecase/impl/`. ViewModels depend
  on the interface, so they are trivially fakeable without a mocking library. The simpler ones
  are `fun interface`s, so a fake is a one-line lambda.
- **`operator fun invoke`** on use cases keeps call sites reading as `getBuckets()`.
- **`ApiResponse<T>`** (`Loading` / `Success` / `Error`) is the single transport for
  asynchronous results, surfaced to the UI as `Flow<ApiResponse<T>>`.
- **Reads are network-first with the cache as fallback.** `StorageRepositoryImpl` hits Supabase,
  mirrors the result into SQLDelight on success, and falls back to the cache only when the
  request throws. An empty cache rethrows the original exception rather than showing a
  misleading empty state, so the cache is a resilience layer, not a read-through cache.
- **Every cached table is keyed by `credential_id`.** All five tables carry it in their primary
  key, so multiple Supabase projects share one database file with no cross-project leakage.
  `SupabaseClientManager` holds the active client as a `StateFlow<SupabaseClient?>`; switching
  credentials emits a new client and `App.kt` re-routes navigation in response.
- **Platform differences are narrow.** Only clipboard, file writing, external viewers, the
  SQLDelight driver and the settings backend are `expect`/`actual` — which is what keeps the
  shared-code figure at ~95%.
- **DI is 6 shared Koin modules** (database, repository, supabase, usecase, utility, viewmodel)
  plus an `expect fun platformModule()` contributing the platform-specific bindings.

---

## Project structure

```
composeApp/src/
├── commonMain/         172 files — all business logic and UI
│   ├── kotlin/…/core/          formatting, date and file helpers
│   ├── kotlin/…/data/          repositories, datasources, DTOs, network
│   ├── kotlin/…/di/            6 Koin modules + expect platformModule()
│   ├── kotlin/…/domain/        models, ports, use cases, managers
│   ├── kotlin/…/platform/      expect declarations
│   ├── kotlin/…/presentation/  screens, ViewModels, theme, navigation
│   ├── composeResources/       drawables
│   └── sqldelight/             AppDatabase.sq — 5 tables
├── androidMain/        EncryptedSharedPreferences, Android driver, Application
├── iosMain/            Keychain settings, native driver, iOS entry
├── jvmMain/            desktop actuals (experimental)
├── jsMain/ wasmJsMain/ web actuals (experimental — see Platform support)
└── commonTest/         placeholder test

iosApp/                 SwiftUI host (iOSApp.swift → ContentView → ComposeApp)
gradle/libs.versions.toml   version catalog
```

---

## Getting started

### Prerequisites

- **JDK 17+**
- **Android Studio** Ladybug or newer (or IntelliJ IDEA with the KMP plugin)
- **Xcode 15+** — macOS only, for the iOS target
- A **Supabase project** with at least one storage bucket

### 1. Clone and configure

```bash
git clone https://github.com/hieuwu/supabase-storage-client.git
```

```bash
cd supabase-storage-client && cp local.properties.example local.properties
```

You can leave the RevenueCat keys empty — see
[In-app purchases](#in-app-purchases-revenuecat). Android Studio writes `sdk.dir` into
`local.properties` for you on first Gradle sync; add it by hand only if you build purely from
the CLI. `local.properties` is git-ignored and must never be committed.

### 2. Run Android

```bash
./gradlew :composeApp:installDebug
```

Or pick the `composeApp` run configuration in Android Studio.

### 3. Run iOS

Open `iosApp/iosApp.xcodeproj` in Xcode, select a simulator, and run. Gradle builds the
shared framework automatically as part of the Xcode build.

To build the framework on its own:

```bash
./gradlew :composeApp:linkDebugFrameworkIosSimulatorArm64
```

### 4. Add your credentials in-app

On first launch the onboarding flow explains the security trade-off, then asks for:

- **Project URL** — `https://<project-ref>.supabase.co`
- **API key** — anon key or service role key (read [Security model](#security-model) first)

Both are found in your Supabase dashboard under **Project Settings → API**.

### Useful tasks

```bash
./gradlew :composeApp:compileDebugKotlinAndroid
```

```bash
./gradlew :composeApp:assembleDebug
```

```bash
./gradlew allTests
```

---

## Testing

Two suites run on a device or emulator, both against a **real Supabase project**. Neither mocks the
network, and both skip themselves when no test project is configured, so `./gradlew check` stays
green on a machine that has not set one up.

| Suite | Where | What it drives |
|---|---|---|
| Integration | `composeApp/src/integrationTest` (shared by the Android and iOS test targets) | The app's real data layer - `StorageRepositoryImpl`, the Supabase client and the SQLDelight cache - against live storage. No UI. |
| End-to-end UI | `composeApp/src/androidInstrumentedTest/.../ui` | The app's actual Compose screens: onboarding, entering credentials, connecting, creating a bucket, opening it, creating a folder, deleting a bucket. |

The integration suite follows the layout of
[supabase-kt's own integration tests](https://github.com/supabase-community/supabase-kt): real calls
to a real project, with the project supplied from outside the source tree.

### Setting up from a clean clone

Nothing to configure. The test scripts start this repository's own Supabase stack and hand its URL
and service role key to the build:

```bash
scripts/run-android-tests.sh
```

What you need installed: the [Supabase CLI](https://supabase.com/docs/guides/cli) and a running
Docker (for the local stack), a JDK 21, the Android SDK with `ANDROID_HOME` set or `sdk.dir` in
`local.properties`, and for the iOS suite, Xcode. The committed `supabase/config.toml` puts this
project's stack on ports **544xx** rather than the CLI's default 543xx, so it runs alongside
another local Supabase project without clashing.

To start or stop the stack yourself:

```bash
supabase start
```

```bash
supabase stop
```

Nothing hardcodes those ports - the scripts and CI read them back with `supabase status`, so
changing `config.toml` is enough.

### Pointing the tests somewhere else

Optional, and only if you do not want the local stack. Add a project to `local.properties`:

```properties
supabase.test.url=https://<project>.supabase.co
supabase.test.key=<service role key>
```

Or set `SUPABASE_TEST_URL` and `SUPABASE_TEST_KEY` in the environment, which is how CI supplies
them. The values are baked into `BuildKonfig` at build time, because Kotlin/Native can read neither
`local.properties` nor the process environment when the iOS tests run.

The build resolves them in that order - `local.properties`, then the environment, then the local
stack - so a stale entry in `local.properties` silently wins over everything else. That is the
first thing to check if the tests talk to the wrong place.

Use a **throwaway project**: the tests create and delete their own buckets, and managing buckets
needs a service role key. On an **Android emulator** a loopback URL is rewritten to `10.0.2.2`
automatically - the emulator's alias for the host - and debug builds permit cleartext to the
loopback hosts only, so a local stack works without changing the URL.

### Running them

On Android, the script handles the three things that otherwise make these tests fail for reasons
unrelated to the code - a project to talk to, an emulator that is actually booted *and unlocked*,
and the configuration reaching the build:

```bash
scripts/run-android-tests.sh
```

It takes `all` (the default), `unit`, `integration`, `ui`, or a class name - optionally with
`#method` for a single test:

```bash
scripts/run-android-tests.sh ui
```

```bash
scripts/run-android-tests.sh com.hieuwu.supabasestorageclient.ui.ConnectFlowUiTest
```

It starts a local Supabase stack if nothing is configured and no project is reachable, boots an AVD
if no device is connected, and refuses to run against an unreachable project rather than letting
every test skip itself and report a pass.

The underlying Gradle tasks, if you would rather drive them yourself:

```bash
./gradlew :composeApp:connectedDebugAndroidTest
```

That runs both suites on a connected device or emulator. To run one suite:

```bash
./gradlew :composeApp:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.package=com.hieuwu.supabasestorageclient.ui
```

```bash
./gradlew :composeApp:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.package=com.hieuwu.supabasestorageclient.integration
```

On iOS there is an equivalent script. The simulator shares the host's network, so a local stack
needs no address change there:

```bash
scripts/run-ios-tests.sh
```

It takes `all` (the default), `link` to only link the test binaries for both architectures without
running anything, or a class or test name:

```bash
scripts/run-ios-tests.sh FileLifecycleIntegrationTest
```

The script runs the test binary directly rather than through Gradle, because Gradle records every
Kotlin/Native test duration as `0.0` and its report cannot tell a real run from one that skipped
itself - the binary prints real per-test timings and a pass count. It also fails when a filter
matches nothing, which otherwise reports `PASSED 0 tests` and exits 0.

`link` is worth running on its own: the app's framework leaves Firebase to the Xcode app target, so
the test binary has to link GoogleAppMeasurement itself, and only a link catches a regression there.

The Gradle task, if you would rather drive it yourself - bearing the `0.0` timings in mind:

```bash
./gradlew :composeApp:iosSimulatorArm64Test
```

### Emulator requirements

- **The emulator must be unlocked.** The credential store is `EncryptedSharedPreferences`, which is
  unavailable until user 0 is unlocked, so a device sitting on the lock screen or stuck in Direct
  Boot fails every UI test in `@Before`. Wait for the real launcher, not `FallbackHome`.
- **Use an Android 15/16 image.** Espresso 3.7 reflects on `InputManager.getInstance`, which newer
  platform images have removed, so every UI test fails there with a `NoSuchMethodException`.
  `supabuckt_e2e_api35` is a known-good AVD for this.

### Continuous integration

| Trigger | What runs |
|---|---|
| Push to any branch except `main` | Unit tests, and the integration suite on an emulator |
| Push to `main` (what merging a PR produces) | All of the above plus the UI end-to-end flows, and the iOS integration suite |

Workflows live in `.github/workflows`. `branch-push.yml` and `main.yml` are the two triggers; both
delegate to the reusable `_unit-tests.yml`, `_android-instrumented-tests.yml` and `_ios-tests.yml`
so the two paths cannot drift apart.

The UI flows are left to `main` on purpose: they drive the whole app through the emulator and are
far slower than the integration suite, which is not worth paying for on every push to a feature
branch.

On Linux the Android job starts this repository's own Supabase stack with the CLI - which is why
`supabase/config.toml` is committed - and passes its URL and service role key to the build through
`SUPABASE_TEST_URL` and `SUPABASE_TEST_KEY`, exactly as the local scripts do. **No secrets are
needed for the Android jobs.** Because
an unconfigured suite skips itself rather than failing, the job asserts the project is configured
before running anything; otherwise CI would report green having verified nothing.

iOS is the exception. GitHub's macOS runners have no Docker, so there is no local stack to start
there. That job always links the test binaries for both iOS architectures - worth having by itself,
since the Firebase linking described below is easy to break and only a link catches it - and runs
the suite only when the `SUPABASE_TEST_URL` and `SUPABASE_TEST_KEY` repository secrets name a
reachable throwaway project. Without them it links, says so, and does not pretend to have tested.

### Notes

- The integration suite is instrumented on Android rather than a JVM unit test: the Supabase `Auth`
  plugin builds its session store from a real `Context`.
- The iOS **test** binary links `GoogleAppMeasurement` explicitly (see the `linkerOpts` in
  `composeApp/build.gradle.kts`). The app's own framework is static and leaves Firebase to the Xcode
  app target, but a test binary has no Xcode target to do that for it, so the link otherwise fails on
  the `APM*` symbols that FirebaseAnalytics references and does not contain.
- The iOS run prints a `No entry with the key sb-...-session` stack trace. That is the Supabase
  `Auth` plugin logging that no saved session exists, which is expected here - this app authenticates
  with a project key and never signs a user in. It does not fail the tests.
- Text lookups in the UI suite search the *unmerged* semantics tree. Material3 wraps some labels in
  `clearAndSetSemantics` - the extended floating action button's is one - which erases them from the
  merged tree that queries use by default, so a merged lookup fails on text the user can plainly
  read.
- Each flow launches the app with `FLAG_ACTIVITY_CLEAR_TASK`. Without it the nav controller restores
  its saved back stack and a test can open on the screen the previous test left behind.
- The UI suite takes Compose's test clock off auto-advance. Several screens animate forever
  (shimmer placeholders, the connecting spinner), and under the auto-advancing clock there is always
  another frame pending, so `waitForIdle` never returns and tests deadlock rather than fail.
- Uploading a file is not covered by the UI suite: it goes through the system file picker, which is
  outside the app's own UI. Uploads are covered by the integration suite instead.

---

## In-app purchases (RevenueCat)

SupaBuckt is free to use with **up to 2 Supabase projects**. A subscription unlocks
unlimited projects. That single check — in
[`CredentialsViewModel`](composeApp/src/commonMain/kotlin/com/hieuwu/supabasestorageclient/presentation/credentials/CredentialsViewModel.kt)
— is the only functional gate in the app; everything else is presentational.

### Building without RevenueCat

**You do not need a RevenueCat account to build, run, or develop this app.** Leave both keys
blank. `BuildKonfig` then compiles an empty string, `Purchases.configure("")` fails, the
failure is caught, and `isPro` stays `false`. Every storage feature works normally on the free
tier. The one path that will not behave is the paywall itself: opening it with no key shows
RevenueCat's error state instead of a real offering.

### How the keys are wired

Keys live in `local.properties`, which is git-ignored and never checked in. At Gradle
configuration time `composeApp/build.gradle.kts` loads that file and reads
`revenuecat.api.key.android` and `revenuecat.api.key.ios`, falling back to an empty string
when either is absent. BuildKonfig then generates `BuildKonfig.REVENUECAT_API_KEY` separately
for each target — `android`, `iosArm64` and `iosSimulatorArm64` — so the Android binary embeds
only the `goog_` key and the iOS binaries only the `appl_` key. `PurchaseRepositoryImpl` reads
that generated constant and passes it to `Purchases.configure`, meaning no key ever appears in
source, and swapping accounts is a one-line change in an untracked file.

> **On key sensitivity.** These are RevenueCat **public SDK keys**. They are designed to be
> embedded in client binaries — anyone can extract them from any shipped app, and they cannot
> move money, issue refunds, or read another account's data. They are *not* the same class of
> secret as a RevenueCat **secret key** (`sk_…`), which must only ever live on a server.
> They are still account-scoped, so use your own rather than someone else's, and keep them out
> of version control as this project does.

### Setting it up for your own fork

1. Create a project at [app.revenuecat.com](https://app.revenuecat.com).
2. Connect your App Store Connect and Google Play Console apps.
3. Create your products and an **Offering** marked *current*.
4. Copy **Project settings → API keys → Public SDK key** for each platform into
   `local.properties`.
5. Design the paywall in RevenueCat's dashboard — the app renders it via
   RevenueCat UI's `Paywall` composable, so no code change is needed.

Note that `PurchaseRepositoryImpl` reads `customerInfo.activeSubscriptions` rather than a
named entitlement, so any active subscription grants Pro. If you prefer entitlement-based
gating, change `updateProStatus`.

### StoreKit local testing (iOS)

`iosApp/*.storekit` files drive local purchase testing in Xcode without App Store Connect.
`Premium.storekit` carries a placeholder for the subscription-offer signing key:

```json
"privateKey" : "PROVIDE_THIS_FROM_APPSTORE_CONNECT"
```

Paste your own key there for local testing only, and **do not commit it**. Use
`git update-index --skip-worktree iosApp/Premium.storekit` while testing if you want to be
sure it cannot be staged by accident.

### Release signing (Android)

The release signing config reads environment variables, so no keystore or password is stored
in the repo:

```bash
export ANDROID_KEYSTORE_FILE=/path/to/release.jks
export ANDROID_KEYSTORE_PASSWORD=…
export ANDROID_KEY_ALIAS=…
export ANDROID_KEY_PASSWORD=…
```

---

## Security model

**SupaBuckt is a client-only app. It has no backend, no telemetry, and no account system.**
Your credentials go from your device to Supabase and nowhere else.

### Where credentials are stored

| Platform | Backing store | Encrypted at rest |
| --- | --- | --- |
| Android | `EncryptedSharedPreferences` — AES256-SIV keys, AES256-GCM values, Keystore-backed master key | Yes |
| iOS | Keychain (`KeychainSettings`, service `SupabaseClient`) | Yes |
| Desktop (JVM) | `java.util.prefs` | **No — plaintext** |
| Web (JS/Wasm) | `localStorage` | **No — plaintext** |

Only Android and iOS are shipped. Do not enter production credentials into the experimental
desktop or web targets.

### About the service role key

The app accepts either an anon key or a service role key, and the onboarding flow shows an
explicit warning before you paste one. To be direct about the trade-off:

- A **service role key bypasses Row Level Security entirely.** It grants full read and write
  access to your database and storage. Anyone who extracts it from your device has complete
  control of that project.
- An **anon key** respects RLS and is the safer choice. Use it, plus storage policies scoped
  to what you need, unless you specifically require admin operations.
- Either way, only paste keys on a device you trust, and rotate any key you have entered on a
  device you no longer control.

### Reporting a vulnerability

Please open a private security advisory on GitHub rather than a public issue.

---

## Platform support

The shared code compiles for five targets, but they are not equally finished. Being blunt
about this so nobody wastes an afternoon:

| Target | Status | Notes |
| --- | --- | --- |
| **Android** | ✅ Production | On Google Play. minSdk 30, targetSdk 36. |
| **iOS** | ✅ Production | On the App Store. arm64 + simulator arm64. |
| **Desktop (JVM)** | 🧪 Experimental | Compiles and runs. No RevenueCat (excluded from the JVM configuration), credentials stored in plaintext. |
| **Web (JS)** | ❌ Not functional | `DatabaseDriverFactory` throws — the SQLDelight web-worker driver is not wired up. |
| **Web (Wasm)** | ❌ Not functional | Same. |

Making the web targets work means implementing the SQLDelight web-worker driver in
`jsMain`/`wasmJsMain` — a well-scoped first contribution if you are interested.

---

## Contributing

Contributions are welcome. A few things that will make a PR easy to merge:

- Keep `domain/` free of framework imports — no Supabase, SQLDelight or Compose types.
- New behaviour goes in a use case, not in a ViewModel.
- Follow the existing interface + `impl` pairing for use cases, and register both in the
  relevant Koin module.
- New cached tables must be keyed by `credential_id`.
- Never commit `local.properties`, keystores, `.aab`/`.apk` files, or a real StoreKit private key.

Good first issues: the SQLDelight web driver, desktop credential encryption, and test coverage
— `commonTest` is currently a placeholder, and the use-case interfaces make the domain layer
straightforward to test without mocks.

---

## License

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE).

```
Copyright 2026 Hieu Vu

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
```

"SupaBuckt" and the SupaBuckt icon are not covered by the Apache-2.0 grant. Please use your
own name and branding if you publish a derivative to an app store.

---

<div align="center">

Built for the Supabase community by [@hieuwu](https://github.com/hieuwu)

</div>
