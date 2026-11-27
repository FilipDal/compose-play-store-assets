# compose-play-store-assets

Generate Play Store screenshots for your Android app with Jetpack Compose and `@Preview`.

You design each store screenshot as a composable: a background, a headline, and one or more device
mockups that show your real app screens with mock data. You see it in the Android Studio preview
while you work. One Gradle task renders every screenshot to a ready-to-upload PNG, on the JVM, with
no emulator, no device and no design tool.

> **Status:** pre-release. Nothing is published yet; the first release will be 0.1.0. See
> [CHANGELOG.md](CHANGELOG.md) and [Status](#status).

## Installation

The plugin is published to the Gradle Plugin Portal, and the runtime library it uses to Maven
Central. Your `settings.gradle.kts` needs both repositories (a new Android Studio project already
has them):

```kotlin
// settings.gradle.kts
pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
```

Apply the plugin in every Android application or library module that contains assets, after the
Android and Compose compiler plugins:

```kotlin
// app/build.gradle.kts
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("io.github.filipdal.composePlayStoreAssets") version "0.0.1"
}
```

That is all. The plugin adds the runtime library
(`io.github.filipdal.composeplaystoreassets:compose-play-store-assets`, same version as the plugin)
to `implementation` for you, so do not declare it yourself. It also adds the renderer, but only to
an isolated render classpath (see [Isolation from your tests](#isolation-from-your-tests)). You do
not apply KSP and you write no test code.

## Usage

Annotate a composable with `@PlayStoreAsset`. Its `@Preview` `widthDp` / `heightDp` set the image
size, with 1 dp = 1 px (1080×1920 when there is no `@Preview`).

```kotlin
@PlayStoreAsset(name = "dashboard_phone")
@Preview(widthDp = 1080, heightDp = 1920)
@Composable
fun DashboardPhoneAsset() {
    Column(Modifier.fillMaxSize().background(Color(0xFFB4D9EF))) {
        Text(stringResource(R.string.store_headline_dashboard), fontSize = 92.sp)
        DeviceMockup(
            modifier = Modifier.fillMaxWidth(0.8f),
            displayConfig = DisplayConfig.Phone,
            frameConfig = FrameConfig(
                frameColor = Color.Black,
                frameThickness = 12.dp,
                frameCornerRadius = 36.dp,
                shadowSize = 24.dp,
            ),
            statusBar = { SystemStatusBar() },
            navigationBar = { SystemNavigationBar() },
        ) {
            DashboardScreen(state = MockData.dashboard)
        }
    }
}
```

```
./gradlew generatePlayStoreAssets
→ app/build/outputs/play-store-assets/dashboard_phone.png
```

With product flavors, each flavor writes to `build/outputs/play-store-assets/<flavor>/`.

For the common layout of a headline above a device, use a ready-made template instead of building
it yourself. Padding and font sizes scale with the canvas:

```kotlin
@PlayStoreAsset(name = "transactions_phone")
@Preview(widthDp = 1080, heightDp = 1920)
@Composable
fun TransactionsPhoneAsset() {
    ShowcaseTemplate(
        headline = stringResource(R.string.store_headline_transactions),
        subtitle = stringResource(R.string.store_subtitle_transactions),
        background = SolidColor(Color(0xFFB4D9EF)),
        statusBar = { SystemStatusBar() },
        navigationBar = { SystemNavigationBar() },
    ) {
        TransactionsScreen(state = MockData.transactions)
    }
}
```

The runtime library provides:

- `@PlayStoreAsset(name)`: marks an asset. `name` is the PNG file name.
- `DeviceMockup`: shows your screen content in a simulated device, with an optional frame and shadow.
  Its optional `statusBar` slot draws a status bar on top of the content, in the top
  `statusBarHeight` of the screen: `DeviceMockup(statusBar = { SystemStatusBar() }) { ... }`.
  Without it nothing is drawn there and the app's own background shows. The `navigationBar` slot
  does the same in the bottom `navigationBarHeight`:
  `DeviceMockup(navigationBar = { SystemNavigationBar() }) { ... }`.
- `SystemStatusBar`: a ready-made, platform-neutral status bar for that slot, with a clock on the
  start side and wifi, signal and battery icons on the end side. `time`, `contentColor` (dark in
  light mode, light in dark mode by default), `backgroundColor`, `signalLevel`, `wifiLevel`,
  `batteryLevel` and `isCharging` are customizable, and it scales with the bar height. Pass your
  own composable to the slot for a different look.
- `SystemNavigationBar`: a ready-made navigation bar for the `navigationBar` slot, in
  `SystemNavigationBarStyle.Gesture` (a centered handle, the default, for the default 24 dp bar)
  or `ThreeButton` (back, home and recents, usually with `navigationBarHeight = 48.dp`).
  `contentColor` (follows dark mode like `SystemStatusBar`) and `backgroundColor` are
  customizable, and it scales with the bar height.
- `DisplayConfig`: the simulated display (`Phone`, `Tablet7`, `Tablet10` presets, or your own).
  `screenWidth` / `screenHeight`, `densityDpi`, `fontScale` and `isDarkMode` reach the content
  through `LocalConfiguration` and `LocalDensity`, so `isSystemInDarkTheme()` follows `isDarkMode`.
  `LocalContext` resources use the same configuration, so `stringResource`, `colorResource`,
  `painterResource` and qualifiers such as `values-night` or `drawable-night` follow it too.
  `statusBarHeight` and `navigationBarHeight` (24 dp each by default, `0.dp` for none) become the
  content's `WindowInsets.statusBars` / `navigationBars`, so edge-to-edge screens keep their top
  and bottom bars clear of the system bars as on a real phone, and host window insets never leak in.
- `FrameConfig`: frame color, thickness, corner radius and shadow.
- Templates in `io.github.filipdal.composeplaystoreassets.templates`: `ShowcaseTemplate` (headline
  and optional subtitle on top, the device fitted below) and `CroppedShowcaseTemplate` (a larger
  device that bleeds off the bottom edge). Both take a `background` brush, text styles,
  `displayConfig`, `frameConfig` and the `statusBar` / `navigationBar` slots of `DeviceMockup`, and
  have an overload with a `headline` slot for your own composable. `ShowcaseTemplateDefaults` holds
  their default background, text styles and phone frame.

The build fails, listing every problem, when two assets share a `name`, a `name` is not a valid file
name (letters, digits, `.`, `_`, `-`), an annotated function is private, not `@Composable`,
declared in a class instead of at top level or in an `object`, has parameters without default
values or more than one `@Preview`, or when no asset is found at all.

### Feature graphic

A feature graphic is an asset with the size 1024×500. `FeatureGraphicTemplate` lays it out in
landscape: the headline (and an optional subtitle) on the left, a device on the right. Set
`deviceRotation` (degrees) to tilt the device, and `deviceCropped = true` for a larger device that
bleeds off the bottom edge. For a logo or other custom content on the left, use the overload with
a `headline` slot.

```kotlin
@PlayStoreAsset(name = "feature_graphic")
@Preview(widthDp = 1024, heightDp = 500)
@Composable
fun FeatureGraphicAsset() {
    FeatureGraphicTemplate(
        headline = stringResource(R.string.store_headline),
        subtitle = stringResource(R.string.store_subtitle),
        background = SolidColor(Color(0xFFB4D9EF)),
        deviceRotation = 8f,
        deviceCropped = true,
        statusBar = { SystemStatusBar() },
    ) {
        DashboardScreen(state = MockData.dashboard)
    }
}
```

The image is written as a 24-bit PNG without alpha, as Google Play requires (see below).

### Locales

Store listings are localized, so screenshots usually are too. List the locales in the build script,
as BCP 47 language tags, and every asset is rendered once per locale:

```kotlin
// app/build.gradle.kts
playStoreAssets {
    locales.set(listOf("en-US", "de-DE", "cs-CZ"))
}
```

```
./gradlew generatePlayStoreAssets
→ app/build/outputs/play-store-assets/en-US/dashboard_phone.png
→ app/build/outputs/play-store-assets/de-DE/dashboard_phone.png
→ app/build/outputs/play-store-assets/cs-CZ/dashboard_phone.png
```

Each folder is named exactly as its tag is written, so use the Play Console locale codes (`en-US`,
`es-419`, ...) to hand the folders to Gradle Play Publisher or fastlane as they are. With product
flavors the locale folders are inside the flavor folder. The list is empty by default, which keeps
one image per asset and no locale folder.

The locale applies to the whole render, inside `DeviceMockup` too: `stringResource` and other
resources resolve your `values-<lang>` translations, `LocalConfiguration.current.locales` and the
default `java.util.Locale` (number, currency and date formatting) follow it, and right-to-left
languages such as `ar` lay out right to left when your app declares `android:supportsRtl="true"`,
as on a device. Write headlines with `stringResource` to translate them too. An invalid tag fails
the build with a message that names it. The [Google Play checks](#google-play-checks) run on every
locale's images and name the folder, for example `cs-CZ/dashboard_phone`.

### Google Play checks

After rendering, every image is classified by its size and checked against the Google Play upload
rules of its class
([Play Console Help: Add preview assets](https://support.google.com/googleplay/android-developer/answer/9866151)):

| Size | Class | Rules |
|---|---|---|
| 1024×500 | Feature graphic | JPEG or 24-bit PNG (no alpha) |
| 512×512 | App icon | 32-bit PNG (with alpha), at most 1024 KB |
| anything else | Screenshot | JPEG or 24-bit PNG (no alpha); each side from 320 px to 3840 px; the long side at most 2.3× the short side; at most 8 MB |

Feature graphics and screenshots are flattened onto white and written as 24-bit PNGs, so they never
have an alpha channel. Icons keep their alpha.

`generatePlayStoreAssets` fails with one message that lists every problem of every asset, for
example `dashboard_phone (400x2000): long side is more than 2.3x the short side`. To get warnings
instead and keep the images:

```kotlin
// app/build.gradle.kts
playStoreAssets {
    failOnPlayStoreViolations.set(false)
}
```

## Isolation from your tests

Rendering runs in its own `playStoreAssets` build type (a copy of `debug`), and it never touches
your tests or your release build:

- `test`, `check`, `testDebugUnitTest` and every other test task of yours never render assets, and
  `generatePlayStoreAssets` never runs your tests. Your `src/test` sources are not even compiled for
  the render task.
- Robolectric, Roborazzi, JUnit and ClassGraph from the renderer are only on
  `playStoreAssetsUnitTestRuntimeClasspath`, never on `debugUnitTestRuntimeClasspath`,
  `releaseRuntimeClasspath` or any other variant.
- The plugin does not change your `testOptions` (for example `isIncludeAndroidResources`) and does
  not configure test tasks it did not create.

The plugin's functional tests (Gradle TestKit) check the first point against a temporary consumer
build with an application and a library module.

**Version alignment.** Your own test tasks keep exactly the versions you declare. Only the isolated
render classpath sees both: `testImplementation` dependencies also apply to the `playStoreAssets`
unit test, so if you declare, say, Robolectric 4.14.1 and the renderer needs 4.16, Gradle's normal
conflict resolution picks the higher one (4.16) for rendering only. To pin a version for rendering,
use `testPlayStoreAssetsImplementation` or a resolution strategy on
`playStoreAssetsUnitTestRuntimeClasspath`.

## Compatibility

| | Requirement | Notes |
|---|---|---|
| Consumer `minSdk` | 23 or higher | Enforced: the runtime library declares minSdk 23. |
| JDK | 17 or higher | Enforced: the plugin is compiled for Java 17, and Gradle 9 and AGP 9 need 17. Tested with JDK 25. |
| Android Gradle Plugin | Tested with 9.1.1 | Earlier versions are not tested. |
| Gradle | Tested with 9.4.1 | Earlier versions are not tested. |
| Kotlin (and Compose compiler plugin) | Tested with 2.3.20 | Earlier versions are not tested. |
| Compose BOM | Tested with 2026.03.01 | |
| `compileSdk` | Tested with 36 | |

Both `com.android.application` and `com.android.library` modules are supported.

## How it works

```
@PlayStoreAsset composables (main source set, annotation kept in the .class files)
        │  generatePlayStoreAssets
        ▼
testPlayStoreAssetsUnitTest   isolated "playStoreAssets" build type (copy of debug); runs only
        │                     PlayStoreAssetsRenderer from compose-play-store-assets-renderer
        │  ClassGraph scans the classpath for @PlayStoreAsset, checks the declarations,
        │  then Robolectric + Roborazzi render each one
        ▼
build/outputs/play-store-assets/[<locale>/]<name>.png
```

The plugin:

1. adds a `playStoreAssets` build type based on `debug`, and enables a unit-test component (with
   Android resources) for that variant only;
2. adds the runtime library to `implementation`, and the renderer (which brings Robolectric,
   Roborazzi, JUnit and ClassGraph) to `testPlayStoreAssetsImplementation` only;
3. points that variant's test task at the renderer class alone, and takes the task out of `test`;
4. registers `generatePlayStoreAssets` (group "play store assets"), which also reports images that
   break a Google Play upload rule.

## Modules

| Module | Kind | Contents |
|---|---|---|
| `compose-play-store-assets` | Android library (Maven Central) | `@PlayStoreAsset`, `DeviceMockup`, `SystemStatusBar`, `SystemNavigationBar`, `DisplayConfig`, `FrameConfig`, showcase templates |
| `compose-play-store-assets-renderer` | Android library (Maven Central) | Classpath scanner and render entry point; only on the isolated render classpath |
| `compose-play-store-assets-gradle-plugin` | Gradle plugin (included build, Gradle Plugin Portal) | Build type, dependency wiring, tasks |
| `sample-app` | Android app | Mock finance app with en/cs/es strings, used as the end-to-end demo |

Releasing is described in [PUBLISHING.md](PUBLISHING.md).

## Status

### Works today

- [x] `@PlayStoreAsset` + `@Preview` → one PNG per composable
- [x] `DeviceMockup` with phone / 7" tablet / 10" tablet presets, an optional frame with shadow, and
  `DisplayConfig` dark mode, density and font scale applied to the content
- [x] Optional status bar overlay in `DeviceMockup` with a customizable `SystemStatusBar`
- [x] Optional navigation bar overlay in `DeviceMockup` with `SystemNavigationBar` (gesture handle
  or three buttons)
- [x] `values-night` and other qualified resources read through `LocalContext` follow
  `DisplayConfig` inside `DeviceMockup`
- [x] **Templates:** `ShowcaseTemplate` and `CroppedShowcaseTemplate` in the runtime library
- [x] **Feature graphic** (1024×500) as a supported asset, with `FeatureGraphicTemplate`
- [x] `generatePlayStoreAssets` task with output in `build/outputs/play-store-assets/`
- [x] **Localization:** `playStoreAssets { locales }` renders every asset for each locale, into a
  folder per locale, for example `play-store-assets/en-US/dashboard_phone.png`
- [x] Isolated build type, kept out of `test` / `check`; no KSP or code generation (classpath scanning)
- [x] Clear build errors for duplicate or invalid names and unrenderable functions
- [x] **Play Store checks:** fail or warn when an image breaks Play size, aspect-ratio, alpha or
  file-size rules; screenshots and feature graphics are written without alpha
- [x] Gradle TestKit functional tests for the plugin; unit tests for the scanner and `DeviceMockup`
- [x] Publishing setup with explicit API and API dumps (see [PUBLISHING.md](PUBLISHING.md))

## Design principles

- **The annotation is a marker, not a config.** `@PlayStoreAsset` takes only `name`. Look and layout
  (device size, frame, colors, headline) belong in Compose code, never in annotation parameters.
- **Reusable building blocks over options.** New capabilities ship as composables in the runtime
  library, not as plugin flags.
- **`@Preview` defines the canvas.** `widthDp`/`heightDp` set the output image size, so the IDE
  preview and the PNG match.
- **Minimal setup.** Applying the plugin is enough. No KSP, no test code, no code generation.
- **Simple, modern build.** As few modules as possible, current AGP/Kotlin APIs, no reliance on
  internals.

Non-goals: uploading to the Play Console (use Gradle Play Publisher or fastlane `supply` on the
output folder), capturing screenshots from a running app or emulator, a visual editor, and the View
system.

## Open questions

1. **Where assets live.** Assets are in the main source set today, so their code ships in release
   unless R8 removes it. Keep that, or support a dedicated source set?

## Run the sample

```
./gradlew :sample-app:generatePlayStoreAssets
```

PNGs appear in `sample-app/build/outputs/play-store-assets/en-US/` and `cs-CZ/`. To run it against artifacts published
to mavenLocal instead of the local projects, see [PUBLISHING.md](PUBLISHING.md#try-a-local-build-from-mavenlocal).

## Ticket factory (development harness)

A small Claude Code setup for working on this repo through tickets.

- **Manager:** in Claude Code, run `/manager <requirement or bug report>`. It proposes tickets, waits for your approval, and dispatches engineer agents, each in its own git worktree and branch. `/manager status` shows where things stand. Nothing is merged until you say so, and nothing is pushed.
- **Board:** `node tools/board/server.mjs`, then open http://127.0.0.1:4577. Read-only kanban; the manager starts it for you if it is not running.
- **Files:** manager rules in `.claude/skills/manager/SKILL.md`, engineer rules in `.claude/agents/engineer.md`, tickets in `.factory/tickets/` (not committed).

## License

See [LICENSE](LICENSE).
