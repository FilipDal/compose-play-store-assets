# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

First public release, planned as 0.1.0. The plugin `io.github.filipdal.composePlayStoreAssets` goes
to the Gradle Plugin Portal; `io.github.filipdal.composeplaystoreassets:compose-play-store-assets`
and `compose-play-store-assets-renderer` go to Maven Central, all at the same version.

### Added

- Gradle plugin `io.github.filipdal.composePlayStoreAssets` with a `generatePlayStoreAssets` task
  that renders every `@PlayStoreAsset` composable to
  `build/outputs/play-store-assets/<name>.png` (`<flavor>/<name>.png` with product flavors), on the
  JVM with Robolectric and Roborazzi. Works in `com.android.application` and `com.android.library`
  modules and with the Gradle configuration cache.
- Applying the plugin is the whole setup: it adds the runtime library and the renderer at its own
  version. Assets are found by scanning the compiled classpath, so there is no KSP and no generated
  code.
- Rendering runs in an isolated `playStoreAssets` build type. `test` and `check` never render
  assets, `generatePlayStoreAssets` never runs your own tests, the renderer's dependencies
  (Robolectric, Roborazzi, JUnit, ClassGraph) never reach your test or release classpaths, and your
  `testOptions` are left unchanged.
- `@PlayStoreAsset(name)` annotation. The image size comes from the function's `@Preview`
  `widthDp` / `heightDp` (1 dp = 1 px), or 1080×1920 without one.
- `DeviceMockup` composable with `DisplayConfig` presets (`Phone`, `Tablet7`, `Tablet10`) and an
  optional `FrameConfig` frame with shadow. `DisplayConfig.isDarkMode`, `densityDpi` and `fontScale`
  reach the content through `LocalConfiguration` and `LocalDensity`; the content is laid out at
  exactly `screenWidth` dp and clipped to the frame's inner corners. `LocalContext` wraps the host
  context with resources built from the same configuration, so `stringResource`, `colorResource`,
  `painterResource` and qualifiers such as `values-night` follow `DisplayConfig` too.
- Simulated window insets in `DeviceMockup`: `DisplayConfig.statusBarHeight` and
  `navigationBarHeight` (24 dp by default in every preset, `0.dp` for no bar) are reported to the
  content as `WindowInsets.statusBars` and `navigationBars` in device dp, and therefore through
  `systemBars`, `safeDrawing` and `safeContent`. Edge-to-edge screens such as a material3 `Scaffold`
  lay out inside the bars as on a real device; the host window's insets never reach the content.
- Optional status bar overlay: `DeviceMockup(statusBar = { SystemStatusBar() }) { ... }` draws a
  status bar on top of the screen content, across the screen width and `statusBarHeight` tall,
  without changing the insets. `SystemStatusBar` is a platform-neutral bar drawn in code (clock,
  wifi, signal and battery with optional charging bolt) with a customizable `time`, `contentColor`
  (follows the mockup's dark mode by default), `backgroundColor`, `signalLevel`, `wifiLevel`,
  `batteryLevel` and `isCharging`. It scales with the bar height. Without the slot nothing is drawn.
- Optional navigation bar overlay, the bottom counterpart of the status bar:
  `DeviceMockup(statusBar = { SystemStatusBar() }, navigationBar = { SystemNavigationBar() }) { ... }`
  draws a navigation bar on top of the screen content, across the screen width and
  `navigationBarHeight` tall, without changing the insets. `SystemNavigationBar` is drawn in code
  in `SystemNavigationBarStyle.Gesture` (a centered handle, for the default 24 dp bar) or
  `ThreeButton` (back triangle, home circle and recents square, usually with
  `navigationBarHeight = 48.dp`), with a customizable `contentColor` (follows the mockup's dark
  mode by default) and `backgroundColor`. It scales with the bar height. Without the slot nothing
  is drawn.
- Showcase templates in `io.github.filipdal.composeplaystoreassets.templates`, built on
  Compose Foundation only: `ShowcaseTemplate(headline, subtitle, background) { YourScreen() }`
  puts a headline and optional subtitle at the top of the canvas and fits a `DeviceMockup` below
  it, and `CroppedShowcaseTemplate` shows a larger device that bleeds off the bottom edge. Padding
  and default font sizes are relative to the canvas. Both pass `displayConfig`, `frameConfig`,
  `statusBar` and `navigationBar` through to the mockup, have an overload with a
  `headline: @Composable () -> Unit` slot, and take their defaults from `ShowcaseTemplateDefaults`.
- `FeatureGraphicTemplate` in the templates package for the 1024×500 Google Play feature graphic:
  the headline and optional subtitle (or your own `headline` slot, such as a logo) on the left and
  a `DeviceMockup` on the right, optionally tilted with `deviceRotation` or bleeding off the bottom
  edge with `deviceCropped`. It takes the same `background`, text styles, `displayConfig`,
  `frameConfig` and bar slots as the showcase templates. The sample app has a `feature_graphic`
  asset.
- Build failures that list every problem at once: duplicate or invalid asset names, private
  functions, functions that are not `@Composable` or are declared in a class, parameters without
  default values, more than one `@Preview`, and no assets found.
- Google Play checks after rendering: each image is classified by size (1024×500 feature graphic,
  512×512 app icon, anything else a screenshot) and checked against the Play upload rules of its
  class: screenshot sides from 320 px to 3840 px with the long side at most 2.3× the short side and
  at most 8 MB, icon at most 1024 KB. Screenshots and feature graphics are flattened onto white and
  written as 24-bit PNGs without alpha; icons keep their alpha. `generatePlayStoreAssets` fails
  with one message listing every problem per asset, or warns with
  `playStoreAssets { failOnPlayStoreViolations.set(false) }`.
- Localized assets: `playStoreAssets { locales.set(listOf("en-US", "cs-CZ")) }` (BCP 47 tags)
  renders every asset once per locale to `play-store-assets[/<flavor>]/<locale>/<name>.png`, with
  the locale applied to the whole Robolectric environment, so `stringResource`,
  `LocalConfiguration.locales`, the default `java.util.Locale` and the right-to-left layout
  direction follow it, inside `DeviceMockup` too. Each locale's images get the Google Play checks.
  Empty by default, which keeps the flat layout. The list is an input of the render task, and an
  invalid tag fails the build with a message that names it.
- The runtime library supports `minSdk` 23 and needs Compose UI and Foundation, not Material 3.
- Kotlin explicit API mode and checked-in public API dumps for all published modules.

[Unreleased]: https://github.com/FilipDal/compose-play-store-assets/commits/main
