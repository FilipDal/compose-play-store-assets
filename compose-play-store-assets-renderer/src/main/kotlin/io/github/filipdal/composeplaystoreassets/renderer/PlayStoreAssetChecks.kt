package io.github.filipdal.composeplaystoreassets.renderer

import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * Google Play asset classes. A rendered image is classified by its size alone: 1024×500 is the
 * feature graphic, 512×512 the app icon, and anything else a screenshot.
 */
internal enum class PlayStoreAssetType {
    Screenshot,
    FeatureGraphic,
    Icon,
    ;

    companion object {
        fun of(width: Int, height: Int): PlayStoreAssetType = when {
            width == FEATURE_GRAPHIC_WIDTH && height == FEATURE_GRAPHIC_HEIGHT -> FeatureGraphic
            width == ICON_SIZE && height == ICON_SIZE -> Icon
            else -> Screenshot
        }
    }
}

/** What the Play rules look at in one rendered PNG. */
internal data class RenderedAsset(
    val name: String,
    val width: Int,
    val height: Int,
    val hasAlpha: Boolean,
    val fileSizeBytes: Long,
) {
    val type: PlayStoreAssetType get() = PlayStoreAssetType.of(width, height)
}

// Google Play upload rules, from "Add preview assets to showcase your app", checked 2026-11-26:
// https://support.google.com/googleplay/android-developer/answer/9866151
//
// - App icon: 32-bit PNG (with alpha), 512 px by 512 px, maximum file size 1024 KB.
// - Feature graphic: JPEG or 24-bit PNG (no alpha), 1024 px by 500 px.
// - Screenshots: JPEG or 24-bit PNG (no alpha), minimum dimension 320 px, maximum dimension
//   3840 px, and for standard phone and tablet screenshots the maximum dimension can't be more
//   than 2.3 times as long as the minimum dimension. Up to 8 MB each.
internal const val ICON_SIZE = 512
internal const val ICON_MAX_BYTES = 1024L * 1024
internal const val FEATURE_GRAPHIC_WIDTH = 1024
internal const val FEATURE_GRAPHIC_HEIGHT = 500
internal const val SCREENSHOT_MIN_SIDE = 320
internal const val SCREENSHOT_MAX_SIDE = 3840
internal const val SCREENSHOT_MAX_BYTES = 8L * 1024 * 1024

/** Checks rendered images against the Google Play rules of their [PlayStoreAssetType]. */
internal object PlayStoreAssetChecks {

    /** Every rule [asset] breaks, in a fixed order; empty if it passes. */
    fun problems(asset: RenderedAsset): List<String> = when (asset.type) {
        PlayStoreAssetType.Screenshot -> screenshotProblems(asset)
        PlayStoreAssetType.FeatureGraphic -> listOfNotNull(
            "has an alpha channel; a feature graphic must be a JPEG or 24-bit PNG (no alpha)"
                .takeIf { asset.hasAlpha },
        )
        PlayStoreAssetType.Icon -> listOfNotNull(
            "has no alpha channel; the app icon must be a 32-bit PNG (with alpha)"
                .takeIf { !asset.hasAlpha },
            "file is ${asset.fileSizeBytes} bytes; the app icon can be at most 1024 KB"
                .takeIf { asset.fileSizeBytes > ICON_MAX_BYTES },
        )
    }

    /**
     * One line for [asset] listing every problem, for example
     * `dashboard_phone (400x2000): long side is more than 2.3x the short side`, or null if it passes.
     */
    fun violation(asset: RenderedAsset): String? = problems(asset).takeIf { it.isNotEmpty() }
        ?.joinToString(separator = "; ", prefix = "${asset.name} (${asset.width}x${asset.height}): ")

    private fun screenshotProblems(asset: RenderedAsset): List<String> {
        val short = minOf(asset.width, asset.height)
        val long = maxOf(asset.width, asset.height)
        return listOfNotNull(
            "short side is less than $SCREENSHOT_MIN_SIDE px".takeIf { short < SCREENSHOT_MIN_SIDE },
            "long side is more than $SCREENSHOT_MAX_SIDE px".takeIf { long > SCREENSHOT_MAX_SIDE },
            // long / short > 2.3, in integers.
            "long side is more than 2.3x the short side".takeIf { long * 10L > short * 23L },
            "has an alpha channel; screenshots must be JPEG or 24-bit PNG (no alpha)".takeIf { asset.hasAlpha },
            "file is ${asset.fileSizeBytes} bytes; screenshots can be at most 8 MB"
                .takeIf { asset.fileSizeBytes > SCREENSHOT_MAX_BYTES },
        )
    }
}

/**
 * Prepares a rendered image for upload. Icons keep their alpha and become 32-bit ARGB. Every other
 * image is drawn onto an opaque white background and becomes 24-bit RGB, so the "no alpha" rule
 * passes by construction.
 */
internal fun BufferedImage.toPlayStoreImage(): BufferedImage {
    val icon = PlayStoreAssetType.of(width, height) == PlayStoreAssetType.Icon
    val result = BufferedImage(width, height, if (icon) BufferedImage.TYPE_INT_ARGB else BufferedImage.TYPE_INT_RGB)
    val graphics = result.createGraphics()
    try {
        if (!icon) {
            graphics.color = Color.WHITE
            graphics.fillRect(0, 0, width, height)
        }
        graphics.drawImage(this, 0, 0, null)
    } finally {
        graphics.dispose()
    }
    return result
}

/** Rewrites the PNG [file] with [toPlayStoreImage] and returns what the Play rules check. */
internal fun preparePlayStorePng(name: String, file: File): RenderedAsset {
    val rendered = checkNotNull(ImageIO.read(file)) { "Could not read the rendered image $file." }
    check(ImageIO.write(rendered.toPlayStoreImage(), "png", file)) { "No PNG writer available." }
    val written = checkNotNull(ImageIO.read(file)) { "Could not read the written image $file." }
    return RenderedAsset(
        name = name,
        width = written.width,
        height = written.height,
        hasAlpha = written.colorModel.hasAlpha(),
        fileSizeBytes = file.length(),
    )
}
