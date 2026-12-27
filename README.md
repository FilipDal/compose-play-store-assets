# Compose Play Store Assets

**Generate localized Google Play Store assets directly from Jetpack Compose previews.**

[![Maven Central 0.1.0](https://img.shields.io/badge/Maven_Central-0.1.0-6544ba)](https://repo.maven.apache.org/maven2/io/github/filipdal/composeplaystoreassets/compose-play-store-assets/0.1.0/)
[![License Apache 2.0](https://img.shields.io/badge/license-Apache_2.0-285b58)](LICENSE)

<p align="center">
  <img src="docs/images/dashboard.webp" width="32%" alt="Weekly spending in a cropped phone mockup">
  <img src="docs/images/payment.webp" width="32%" alt="Payment details in a full phone mockup">
  <img src="docs/images/dark.webp" width="32%" alt="The dashboard in dark mode">
</p>

Wrap an existing screen in a store preview, then run one Gradle task whenever your UI or translations change. The [sample app](sample-app/) generated every example on this page.

- **Render on the JVM.** No emulator, KSP or custom test code. Asset generation runs separately from your unit tests.
- **Reuse your Android resources.** Render headlines, screen text and formatted values for each locale.
- **Design in Compose.** Start with a phone or tablet template, or draw your own app icon and feature graphic.
- **Check assets in CI.** Catch invalid image dimensions, formats and file sizes before upload.

[Quick start](#quick-start) · [API and configuration](docs/REFERENCE.md) · [Guide for AI coding agents](docs/AI_AGENTS.md)

## Quick start

To try the sample from this checkout, run `./gradlew :sample-app:generatePlayStoreAssets`. To use your own Compose app or library, follow these steps.

### 1. Apply the Gradle plugin

The runtime and renderer are on Maven Central at **0.1.0**. **Gradle Plugin Portal approval is pending.** For now, [clone the pinned checkout](docs/REFERENCE.md#current-setup) next to your project and add this line inside the existing `pluginManagement` block in `settings.gradle.kts`:

```kotlin
includeBuild("../compose-play-store-assets/compose-play-store-assets-gradle-plugin")
```

With Google Maven and Maven Central enabled, add the plugin after the Android and Compose plugins in your module’s `build.gradle.kts`. It adds both libraries automatically.

```kotlin
plugins {
    // Existing Android and Compose plugins
    id("io.github.filipdal.composePlayStoreAssets")
}
```

### 2. Annotate a preview

Add this top-level function alongside your previews in `src/main`. Replace `SampleApp()` with the screen and fixed data from your preview.

```kotlin
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.filipdal.composeplaystoreassets.PlayStoreAsset
import io.github.filipdal.composeplaystoreassets.templates.ShowcaseTemplate

@PlayStoreAsset(name = "overview")
@Preview(widthDp = 1080, heightDp = 1920)
@Composable
fun OverviewAsset() {
    ShowcaseTemplate(headline = "Your week in numbers") {
        SampleApp()
    }
}
```

Prefer to keep listing code and fixtures out of regular builds? [Use the dedicated source set](docs/REFERENCE.md#isolation-from-your-tests).

### 3. Generate the PNG

```sh
./gradlew :app:generatePlayStoreAssets
```

### 4. Open the result

[View the full-size example](docs/images/overview.webp) or open `app/build/outputs/play-store-assets/overview.png`. Each preview dp becomes one output pixel.

<img src="docs/images/overview.webp" width="220" alt="Quick-start output with the default frame, background and headline">

## Localized screenshots

Replace the literal headline with `stringResource(R.string.store_headline_dashboard)` and translate that resource alongside your UI strings. In the module build script, choose the listing locales.

```kotlin
playStoreAssets {
    locales.set(listOf("en-US", "cs-CZ", "es-ES"))
}
```

<p align="center">
  <img src="docs/images/dashboard.webp" width="32%" alt="English dashboard with US dollars">
  <img src="docs/images/czech.webp" width="32%" alt="Czech dashboard with Czech crowns">
  <img src="docs/images/spanish.webp" width="32%" alt="Spanish dashboard with euros">
</p>

The same [dashboard composition](sample-app/src/main/kotlin/io/github/filipdal/composeplaystoreassets/sample/playstoreassets/PlayStoreAssets.kt) renders in English, Czech and Spanish. Each tag gets a folder, such as `cs-CZ/dashboard_phone.png`. With flavors, the flavor folder comes first.

## Templates and asset types

Use `ShowcaseTemplate` for the whole device, as in the payment screenshot above. Use `CroppedShowcaseTemplate` for a closer look at the top of a screen. Switch `displayConfig` from `DisplayConfig.Phone` to `Tablet7` or `Tablet10` to show a wider layout.

<p align="center">
  <img src="docs/images/tablet.webp" align="middle" width="32%" alt="Dashboard on a 10-inch tablet with three-button navigation">
  <img src="docs/images/feature_graphic.png" align="middle" width="62%" alt="Feature graphic with a tilted phone and headline">
</p>

<img src="docs/images/app_icon.png" width="84" alt="Sample app icon with three chart bars">

Use `FeatureGraphicTemplate` on a 1024 × 500 canvas. For an icon, draw a 512 × 512 preview. The renderer preserves icon alpha and flattens screenshots and feature graphics to RGB. See [Google Play checks](docs/REFERENCE.md#google-play-checks).

## CI/CD

On an Android runner, check out your app and configure Java and the Android SDK. While using the included build, also check out the pinned plugin repository at the path used in settings. Then add these GitHub Actions steps:

```yaml
- run: ./gradlew :app:generatePlayStoreAssets
- uses: actions/upload-artifact@v7
  with:
    name: play-store-assets
    path: app/build/outputs/play-store-assets/**/*.png
    if-no-files-found: error
```

Review the PNGs before sending them to Google Play. The plugin only generates and validates files. See the [sample workflow](.github/workflows/ci.yml).

## Compatibility

The runtime declares **minSdk 23**. The plugin targets **Java 17**. Both Android application and library modules are supported.

Tested together with JDK 25, Android Gradle Plugin 9.1.1, Gradle 9.4.1, Kotlin and Compose compiler plugin 2.3.20, Compose BOM 2026.03.01 and compileSdk 36. Earlier combinations are unverified.

## Documentation and credits

[Reference](docs/REFERENCE.md) · [Troubleshooting](docs/REFERENCE.md#troubleshooting) · [Agent prompt](docs/AI_AGENTS.md#copyable-prompt) · [Changelog](CHANGELOG.md) · [Publishing](PUBLISHING.md)

[Robolectric](https://robolectric.org/) runs Android code on the JVM and [Roborazzi](https://github.com/takahirom/roborazzi) captures the rendered UI.

Licensed under [Apache 2.0](LICENSE).
