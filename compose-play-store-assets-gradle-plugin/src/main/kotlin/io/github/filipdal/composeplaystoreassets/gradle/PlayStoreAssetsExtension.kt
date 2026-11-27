package io.github.filipdal.composeplaystoreassets.gradle

import org.gradle.api.provider.Property

/**
 * The `playStoreAssets { }` block, one per module that applies the plugin. Build-level options
 * only; how an asset looks belongs in Compose code.
 *
 * ```kotlin
 * playStoreAssets {
 *     failOnPlayStoreViolations.set(false)
 * }
 * ```
 */
public abstract class PlayStoreAssetsExtension {

    /**
     * Whether `generatePlayStoreAssets` fails when a rendered image breaks a Google Play upload rule
     * (size, aspect ratio, alpha channel or file size). `true` by default; `false` reports the
     * problems as warnings and keeps the images.
     */
    public abstract val failOnPlayStoreViolations: Property<Boolean>
}
