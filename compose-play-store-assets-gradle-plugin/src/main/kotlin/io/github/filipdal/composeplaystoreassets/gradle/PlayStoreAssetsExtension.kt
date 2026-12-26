package io.github.filipdal.composeplaystoreassets.gradle

import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property

/**
 * The `playStoreAssets { }` block, one per module that applies the plugin. Build-level options
 * only; how an asset looks belongs in Compose code.
 *
 * ```kotlin
 * playStoreAssets {
 *     locales.set(listOf("en-US", "de-DE", "cs-CZ"))
 *     failOnPlayStoreViolations.set(false)
 * }
 * ```
 */
public abstract class PlayStoreAssetsExtension {

    /**
     * Add the runtime to main sources (default). Set to false for assets in
     * `src/playStoreAssets/kotlin` to keep the runtime and its Compose dependencies
     * off the app's normal build and test classpaths.
     */
    public abstract val includeInMain: Property<Boolean>

    /**
     * Whether `generatePlayStoreAssets` fails when a rendered image breaks a Google Play upload rule
     * (size, aspect ratio, alpha channel or file size). `true` by default; `false` reports the
     * problems as warnings and keeps the images.
     */
    public abstract val failOnPlayStoreViolations: Property<Boolean>

    /**
     * The locales to render every asset in, as BCP 47 language tags such as `en-US` or `cs-CZ`.
     *
     * Empty, the default: every asset is rendered once, in the default locale, to
     * `build/outputs/play-store-assets[/<flavor>]/<name>.png`. Otherwise every asset is rendered
     * once per locale to `build/outputs/play-store-assets[/<flavor>]/<locale>/<name>.png`. The folder
     * is named exactly as the tag is written here, so use the Play Console locale codes (`en-US`,
     * `de-DE`, `es-419`, ...) to upload the folders as they are.
     *
     * The locale applies to the whole render: `stringResource` and other resources, the locales in
     * `LocalConfiguration` (inside `DeviceMockup` too), the default `java.util.Locale` and, for
     * right-to-left languages such as `ar`, the layout direction (when the app declares
     * `android:supportsRtl="true"`, as on a device). An invalid tag fails the build.
     */
    public abstract val locales: ListProperty<String>
}
