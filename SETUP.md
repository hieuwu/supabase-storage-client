# Testing setup

How to run this repository's tests, and what to know before adding to them.
For everything else, see [README.md](README.md).

---

Two suites run on a device or emulator, both against a **real Supabase project**. Neither mocks the
network, and both skip themselves when no test project is configured, so `./gradlew check` stays
green on a machine that has not set one up.

| Suite | Where | What it drives |
|---|---|---|
| Integration | `composeApp/src/integrationTest` (shared by the Android and iOS test targets) | The app's real data layer - `StorageRepositoryImpl`, the Supabase client and the SQLDelight cache - against live storage. No UI. |
| Android UI | `composeApp/src/androidInstrumentedTest/.../ui` | The app's actual Compose screens on an emulator: onboarding, entering credentials, connecting, creating a bucket, opening it, creating a folder, deleting a bucket, returning to the credentials screen. |
| iOS UI | `iosApp/iosAppUITests` | XCUITest driving the **real app bundle** on a simulator - the shipped binary, the real keychain, real taps. Currently onboarding, entering credentials and the rejected-key path. |

The integration suite follows the layout of
[supabase-kt's own integration tests](https://github.com/supabase-community/supabase-kt): real calls
to a real project, with the project supplied from outside the source tree.

### How a run fits together

Every suite talks to a real Supabase stack. Locally that stack is this repository's own, started
with the Supabase CLI in Docker, so a clone needs no project of its own and no secrets.

```mermaid
graph TB
    subgraph host["Your machine"]
        scripts["scripts/run-*.sh"]
        gradle["Gradle / xcodebuild"]
        subgraph docker["Docker (Colima or Docker Desktop)"]
            kong["Kong gateway<br/>port 54421"]
            storage["storage-api"]
            auth["auth"]
            rest["postgrest"]
            pg[("Postgres<br/>port 54422")]
            kong --> storage
            kong --> auth
            kong --> rest
            storage --> pg
            auth --> pg
            rest --> pg
        end
        subgraph emu["Android emulator"]
            apk["app + test APK"]
        end
        subgraph sim["iOS simulator"]
            kexe["test.kexe"]
            appios["Supabuckt.app"]
        end
    end

    scripts --> gradle
    scripts -.->|supabase start and status| docker
    gradle --> apk
    gradle --> kexe
    gradle --> appios
    apk -->|10.0.2.2 port 54421| kong
    kexe -->|127.0.0.1 port 54421| kong
    appios -->|127.0.0.1 port 54421| kong
```

The emulator is its own machine, so a loopback address in the config would mean the emulator itself.
`resolveTestUrl` rewrites `127.0.0.1` and `localhost` to `10.0.2.2`, the emulator's alias for the
host. An iOS simulator shares the host's network, so the URL is used as-is.

#### Finding a project, before any test runs

Shared by all three scripts, in `scripts/lib/test-project.sh`.

```mermaid
sequenceDiagram
    autonumber
    actor Dev as You or CI
    participant Script as Test script
    participant Lib as resolve_project
    participant CLI as Supabase CLI
    participant Docker
    participant Kong as Kong gateway

    Dev->>Script: run a suite
    Script->>Lib: where is the test project?
    Lib->>Lib: supabase.test.url in local.properties?
    Lib->>Lib: SUPABASE_TEST_URL in the environment?
    alt neither is set
        Lib->>CLI: supabase start, minus studio, realtime, imgproxy and the rest
        CLI->>Docker: bring up postgres, storage-api, kong, auth, postgrest
        Docker-->>CLI: healthy
        Lib->>CLI: supabase status -o env
        CLI-->>Lib: API_URL and SERVICE_ROLE_KEY
    end
    Lib->>Kong: curl /storage/v1/bucket
    Kong-->>Lib: 200
    Note over Lib: anything but 200 is fatal. An unconfigured suite<br/>skips itself, so a silent pass would mean nothing.
    Lib-->>Script: SUPABASE_TEST_URL and SUPABASE_TEST_KEY exported
```

#### Android: integration suite and UI flows

One Gradle invocation runs both; they differ in what they drive, not in what they talk to.

```mermaid
sequenceDiagram
    autonumber
    participant Script as run-android-tests.sh
    participant ADB as adb and the AVD
    participant Gradle
    participant Test as test APK
    participant App as MainActivity
    participant Kong as Kong gateway
    participant PG as storage-api and Postgres

    Script->>ADB: boot an AVD if none is connected
    ADB-->>Script: sys.boot_completed is 1
    Script->>ADB: wait for the launcher and the package manager
    Script->>ADB: wait until the guest load average drops below 4
    Note over Script,ADB: a freshly booted emulator sits above 35 for minutes.<br/>Instrumenting that early makes system apps ANR and the<br/>test process is killed before a single test runs.
    Script->>Gradle: connectedDebugAndroidTest
    Gradle->>Gradle: BuildKonfig bakes the URL and key into BuildKonfig
    Gradle->>Test: install the app and test APKs
    Test->>Test: resolveTestUrl rewrites loopback to 10.0.2.2

    alt integration test
        Test->>Kong: StorageRepositoryImpl through supabase-kt
        Note over Test: real client, real SQLDelight cache in memory,<br/>credentials supplied by a fake repository. No UI.
    else UI flow
        Test->>App: ActivityScenario launch, FLAG_ACTIVITY_CLEAR_TASK
        Test->>App: tap and type through the Compose semantics tree
        App->>Kong: the app's own repository, unchanged
    end

    Kong->>PG: bucket and object operations
    PG-->>Kong: rows and objects
    Kong-->>Test: JSON
    Test-->>Script: 12 tests, 7 integration and 5 UI flows
```

#### iOS: integration suite

A bare Kotlin/Native binary, spawned as a process on the simulator. Nothing appears on screen.

```mermaid
sequenceDiagram
    autonumber
    participant Script as run-ios-tests.sh
    participant Gradle
    participant Sim as iPhone simulator
    participant Kexe as test.kexe
    participant Kong as Kong gateway

    Script->>Gradle: linkDebugTestIosSimulatorArm64
    Note over Gradle: the test binary links GoogleAppMeasurement itself.<br/>The app's framework is static and leaves Firebase to the<br/>Xcode target, which a test binary does not have.
    Gradle-->>Script: test.kexe
    Script->>Sim: reuse a booted simulator, or boot one
    Script->>Sim: simctl spawn UDID test.kexe
    Sim->>Kexe: run
    Kexe->>Kong: the same shared integration tests, unchanged
    Kong-->>Kexe: JSON
    Kexe-->>Script: 8 tests, 7 integration and 1 shared commonTest
```

#### iOS: UI flows (XCUITest)

The shipped app bundle, installed and driven on a simulator. You can watch this one.

```mermaid
sequenceDiagram
    autonumber
    participant Script as run-ios-ui-tests.sh
    participant Xcode as xcodebuild
    participant Sim as iPhone simulator
    participant Runner as XCUITest runner
    participant App as Supabuckt app
    participant Kong as Kong gateway

    Script->>Script: write TestProject.generated.swift with the URL and key
    Note over Script: xcodebuild's TEST_RUNNER_ prefix injects nothing<br/>into a UI-test runner here, so every flow skipped.<br/>Generating a source file is deterministic instead.
    Script->>Xcode: build-for-testing, once

    loop one invocation per flow
        Script->>Sim: simctl uninstall, then keychain reset
        Note over Script,Sim: the keychain outlives the app, and it holds both the<br/>credentials and the onboarding flag. Uninstalling alone<br/>leaves the next flow already onboarded.
        Script->>Xcode: test-without-building, only-testing one flow
        Xcode->>Sim: install the runner and the app
        Runner->>App: launch
        App->>App: initCrashReporting validates the Firebase key first
        Note over App: the committed Debug plist is a placeholder, and<br/>FIRApp.configure raises an ObjC exception that<br/>Kotlin/Native cannot catch. Checked, not caught.
        Runner->>App: tap "Skip", then the onboarding_acknowledge tag
        Runner->>App: type into credentials_name, _url, _key
        Runner->>App: lower the keyboard, then tap "Add"
        App->>Kong: the app's own repository, through the real keychain
        Kong-->>App: JSON
        App-->>Runner: the bucket list is on screen
    end
    Script-->>Script: all flows passed, or the failures named
```

Unlabelled controls are addressed by test tag: Compose maps `Modifier.testTag` to Espresso's view
tag on Android and to `accessibilityIdentifier` on iOS, so one string works from both suites. Visible
text needs no tag.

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

On iOS there is an equivalent script, which runs both the integration suite and the UI flows. The
simulator shares the host's network, so a local stack needs no address change there:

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
| Push to any branch except `main` | A build of both platforms. **No tests.** |
| Push to `main` (what merging a PR produces) | Unit tests, the integration suite and the Android UI flows on an emulator, plus the iOS integration suite |
| Manual only (`workflow_dispatch`) | The iOS XCUITest flows |

Workflows live in `.github/workflows`. `branch-push.yml` compiles and nothing more: it assembles the
debug APK, links the shared framework for both iOS architectures, and compiles the test sources
without running them, so a test that no longer builds still fails the branch. `main.yml` is where
the suites run, delegating to the reusable `_unit-tests.yml`, `_android-instrumented-tests.yml` and
`_ios-tests.yml`. `ios-ui-tests.yml` is hooked to no git event at all - run it from the Actions tab.

A feature branch gets a build check only because the suites are slow: the Android ones need a booted
emulator, and the iOS UI flows a simulator run per flow. That is not worth paying for on every push.

Note what a branch build does *not* catch. The iOS job links the shared Kotlin framework, not the
Xcode app, so a mistake in `iosApp`'s Swift - the XCUITest target included - gets past it. Building
that target in CI would mean generating `TestProject.generated.swift` first, which is a test
concern, so it is left to `ios-ui-tests.yml`.

On `main`, where the suites actually run, the Linux Android job starts this repository's own Supabase
stack with the CLI - which is why `supabase/config.toml` is committed - and passes its URL and
service role key to the build through `SUPABASE_TEST_URL` and `SUPABASE_TEST_KEY`, exactly as the
local scripts do. **No secrets are needed for the Android jobs.** Because an unconfigured suite
skips itself rather than failing, the job asserts the project is configured before running anything;
otherwise CI would report green having verified nothing.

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
- Text lookups in the **Android** UI suite search the *unmerged* semantics tree. Material3 wraps some labels in
  `clearAndSetSemantics` - the extended floating action button's is one - which erases them from the
  merged tree that queries use by default, so a merged lookup fails on text the user can plainly
  read.
- Each **Android** flow launches the app with `FLAG_ACTIVITY_CLEAR_TASK`. Without it the nav controller restores
  its saved back stack and a test can open on the screen the previous test left behind.
- The **Android** UI suite takes Compose's test clock off auto-advance. Several screens animate forever
  (shimmer placeholders, the connecting spinner), and under the auto-advancing clock there is always
  another frame pending, so `waitForIdle` never returns and tests deadlock rather than fail.

### The iOS UI flows are XCUITest

The Android flows drive Compose in-process through its own test API. iOS does not: those flows are
XCUITest, in `iosApp/iosAppUITests`, and they launch the shipped app bundle on a simulator. You can
watch them - open Simulator and the app taps through onboarding by itself.

What to know before writing a flow:

- **Unlabelled controls need a test tag.** Compose maps `Modifier.testTag` to iOS
  `accessibilityIdentifier`, and since Compose Multiplatform 1.8.0 the accessibility tree syncs
  lazily with no extra setup. Visible text is already addressable, so only controls without it need
  a tag - an icon button, or a text field. The tags live in one place,
  `presentation/testing/UiTestTags.kt`, and are part of the test contract: renaming one breaks the
  suites that use it. The onboarding checkbox is the cautionary tale - a 48x48 button with no label,
  invisible to XCUITest, which left "Get Started" permanently disabled.
- **Only laid-out nodes exist.** Compose publishes what it has laid out, so a control below the fold
  is *absent* from the tree rather than merely unhittable, and waiting for it times out. The
  keyboard causes the same thing by covering the bottom of a sheet: lower it first. `tapSheetButton`
  in `UITestSupport.swift` does both - dismiss the keyboard, then scroll the sheet.
- **State outlives an uninstall.** The app keeps its credentials *and* its onboarding flag in the
  keychain (`KeychainSettings(service = "SupabaseClient")`), and the iOS keychain survives the app
  being deleted. `scripts/run-ios-ui-tests.sh` therefore runs `simctl keychain reset` as well as
  `simctl uninstall`, once per flow, and runs each flow in its own `xcodebuild` invocation so none
  can inherit what the one before it left behind.
- **The project is generated into the bundle.** xcodebuild's `TEST_RUNNER_` prefix looks like the
  way to pass the Supabase URL and key into a UI test and is not - it injects nothing, and every
  flow silently skips. The script writes `TestProject.generated.swift` before building instead. It
  is gitignored, so **a fresh clone must run the script once before the target will build in
  Xcode**.
- **Debug builds need no Firebase secrets.** The committed Debug `GoogleService-Info.plist` is a
  placeholder, and `FIRApp.configure()` raises an *ObjC* exception for a bad key, which
  Kotlin/Native cannot catch - the app aborted at launch in `+[FIRInstallations validateAPIKey:]`
  before any UI existed. `AppCrashlytics` and `AppAnalytics` now check the key before configuring
  and no-op when Firebase is absent, so the app launches without a real config and crash reporting
  is simply off.

### Running the iOS UI flows

```bash
scripts/run-ios-ui-tests.sh                 # every flow
scripts/run-ios-ui-tests.sh ConnectFlowUITests
scripts/run-ios-ui-tests.sh ConnectFlowUITests/testARejectedKeyKeepsTheUserOnTheCredentialsScreen
```

It reuses a booted simulator if there is one, so the run appears on the screen you already have
open, and boots one otherwise.

In CI they are **manual only** - `.github/workflows/ios-ui-tests.yml`, triggered by
`workflow_dispatch`. They are much the slowest tests here (a full Xcode build of the app and the
Kotlin framework, then one simulator run per flow), and GitHub's macOS runners have no Docker, so
they need `SUPABASE_TEST_URL` and `SUPABASE_TEST_KEY` secrets pointing at a hosted throwaway
project rather than a local stack.

### Not covered

- Creating a folder inside a bucket, and the project switcher, have no iOS UI coverage yet. They are
  the next flows to add.
- Uploading a file is not covered by any UI suite: it goes through the system file picker, outside
  the app's own UI. The integration suite covers uploads instead.
