# Compose Play Store Assets reference

[Quick start](../README.md#quick-start) · [Sample compositions](../sample-app/src/main/kotlin/io/github/filipdal/composeplaystoreassets/sample/playstoreassets/PlayStoreAssets.kt) · [Troubleshooting](#troubleshooting)

## Installation

The [runtime](https://repo.maven.apache.org/maven2/io/github/filipdal/composeplaystoreassets/compose-play-store-assets/0.1.0/)
and [renderer](https://repo.maven.apache.org/maven2/io/github/filipdal/composeplaystoreassets/compose-play-store-assets-renderer/0.1.0/)
are on Maven Central at 0.1.0. Gradle Plugin Portal approval is pending.

### Current setup

From the directory containing your Android project, clone this repository as a sibling
and pin the plugin source to the 0.1.0 build. Keep the whole checkout because the
plugin reads the parent version catalog and Gradle properties.

```sh
git clone https://github.com/FilipDal/compose-play-store-assets.git
git -C compose-play-store-assets checkout b921a644ad6158173fe827661e86ace95f341067
```

Merge the following into your existing settings. Keep your existing repositories and filters.
The included build supplies only the plugin. Gradle resolves both Android libraries from Maven Central.

```kotlin
// settings.gradle.kts
pluginManagement {
    includeBuild("../compose-play-store-assets/compose-play-store-assets-gradle-plugin")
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
    id("io.github.filipdal.composePlayStoreAssets")
}
```

The plugin adds the runtime library
(`io.github.filipdal.composeplaystoreassets:compose-play-store-assets`, same version as the plugin)
to `implementation` for you, so do not declare it yourself. It also adds the renderer, but only to
an isolated render classpath (see [Isolation from your tests](#isolation-from-your-tests)). You do
not apply KSP and you write no test code.

### After Plugin Portal approval

Once version 0.1.0 resolves from the Gradle Plugin Portal, remove the included build, keep `gradlePluginPortal()` and replace
the module plugin line with:

```kotlin
id("io.github.filipdal.composePlayStoreAssets") version "0.1.0"
```

## Usage

The examples use placeholder screens, fixtures and string IDs. Replace them with your own.
Import `PlayStoreAsset` from `io.github.filipdal.composeplaystoreassets`, templates from
its `templates` package, device and bar composables from `ui.components`, and configs from `ui.model`.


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
name (start with a letter or digit, then use letters, digits, `.`, `_`, `-`), an annotated function is private, not `@Composable`,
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

Rendering runs in a `playStoreAssets` build type based on `debug`. By default the runtime is
available in `main`, so its Compose dependencies participate in ordinary version resolution.
To keep both the runtime and your listing code out of regular app builds and tests, put all
assets and their fixtures in `src/playStoreAssets/kotlin` and configure the module:

```kotlin
playStoreAssets {
    includeInMain.set(false)
}
```

Select the `playStoreAssets` build variant to edit those previews in Android Studio.
The plugin adds Compose `ui-tooling` to that variant. If Studio reports a layout fidelity
warning for `createConfigurationContext`, check device-specific resources in the generated PNGs.
The following apply in both modes:

- `test`, `check`, `testDebugUnitTest` and every other test task of yours never render assets, and
  `generatePlayStoreAssets` never runs your tests. Your `src/test` sources are not even compiled for
  the render task.
- Robolectric, Roborazzi, JUnit and ClassGraph from the renderer are only on
  `playStoreAssetsUnitTestRuntimeClasspath`, never on `debugUnitTestRuntimeClasspath`,
  `releaseRuntimeClasspath` or any other variant.
- The plugin leaves `testOptions` (including `isIncludeAndroidResources`) and your unit test
  tasks unchanged. When the Roborazzi plugin is present, its aggregate `recordRoborazzi`,
  `compareRoborazzi`, `verifyRoborazzi` and `verifyAndRecordRoborazzi` tasks exclude the
  asset variant. Use `generatePlayStoreAssets` for listing images.
- The asset variant includes `androidx.activity:activity-compose` for the renderer's host activity.
  Its resources are merged only for the asset variant, including in library modules.

The plugin's functional tests (Gradle TestKit) check the first point against a temporary consumer
build with an application and a library module.

**Version alignment.** The renderer does not change your test dependencies. Only the isolated
render classpath sees both: `testImplementation` dependencies also apply to the `playStoreAssets`
unit test, so if you declare, say, Robolectric 4.14.1 and the renderer needs 4.16, Gradle's normal
conflict resolution picks the higher one (4.16) for rendering only. To pin a version for rendering,
use `testPlayStoreAssetsImplementation` or a resolution strategy on
`playStoreAssetsUnitTestRuntimeClasspath`.

## Troubleshooting

| Symptom | Check |
|---|---|
| Plugin not found | While approval is pending, check the sibling checkout and the path in `pluginManagement`. Omit the plugin version for this setup. |
| No assets found | Run the task in the module containing the previews. Use a non-private top-level function or an object member, with at most one direct `@Preview`. |
| Unresolved preview imports | Keep `androidx.compose.ui:ui-tooling-preview` available to the source set. With `includeInMain = false`, move the assets out of `main` and select the asset variant. |
| Missing translations | Check resource qualifiers and hardcoded text, including headlines and preview data. Android falls back to default resources. |
| Wrong dimensions | Set both preview dimensions explicitly. Device presets size the simulated display inside the canvas. |
| Blank or unstable UI | Pass fixed state directly to the screen. Replace live network, database, clock and navigation dependencies with fixtures in the wrapper. |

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

## Modules

| Module | Kind | Contents |
|---|---|---|
| `compose-play-store-assets` | Android library (Maven Central) | `@PlayStoreAsset`, `DeviceMockup`, `SystemStatusBar`, `SystemNavigationBar`, `DisplayConfig`, `FrameConfig`, showcase templates |
| `compose-play-store-assets-renderer` | Android library (Maven Central) | Classpath scanner and render entry point; only on the isolated render classpath |
| `compose-play-store-assets-gradle-plugin` | Gradle plugin (included build, Portal approval pending) | Build type, dependency wiring, tasks |
| `sample-app` | Android app | Mock finance app with en/cs/es strings, used as the end-to-end demo |

See the [changelog](../CHANGELOG.md) and [publishing guide](../PUBLISHING.md).

## Run the sample

```
./gradlew :sample-app:generatePlayStoreAssets
```

The [social preview](images/social_preview.png) is repository artwork. Exclude `social_preview.png` from Play uploads.

PNGs appear in `sample-app/build/outputs/play-store-assets/en-US/`, `cs-CZ/` and `es-ES/`. To run it against artifacts published
to mavenLocal instead of the local projects, see [PUBLISHING.md](../PUBLISHING.md#try-a-local-build-from-mavenlocal).

## License

[Apache License 2.0](../LICENSE)
