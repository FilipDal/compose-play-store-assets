package io.github.filipdal.composeplaystoreassets.renderer

import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayStoreAssetChecksTest {

    private fun asset(
        width: Int,
        height: Int,
        hasAlpha: Boolean = false,
        fileSizeBytes: Long = 1_000,
        name: String = "asset",
    ) = RenderedAsset(name, width, height, hasAlpha, fileSizeBytes)

    private fun problems(width: Int, height: Int, hasAlpha: Boolean = false, fileSizeBytes: Long = 1_000) =
        PlayStoreAssetChecks.problems(asset(width, height, hasAlpha, fileSizeBytes))

    // Classifier

    @Test
    fun classifiesBySize() {
        assertEquals(PlayStoreAssetType.FeatureGraphic, PlayStoreAssetType.of(1024, 500))
        assertEquals(PlayStoreAssetType.Icon, PlayStoreAssetType.of(512, 512))
        assertEquals(PlayStoreAssetType.Screenshot, PlayStoreAssetType.of(1080, 1920))
        // Only the exact sizes count: rotated or near sizes are screenshots.
        assertEquals(PlayStoreAssetType.Screenshot, PlayStoreAssetType.of(500, 1024))
        assertEquals(PlayStoreAssetType.Screenshot, PlayStoreAssetType.of(1024, 501))
        assertEquals(PlayStoreAssetType.Screenshot, PlayStoreAssetType.of(513, 512))
        assertEquals(PlayStoreAssetType.Screenshot, PlayStoreAssetType.of(1024, 1024))
    }

    // Screenshots

    @Test
    fun validScreenshotsPass() {
        assertEquals(emptyList<String>(), problems(1080, 1920))
        assertEquals(emptyList<String>(), problems(1920, 1080))
        assertEquals(emptyList<String>(), problems(320, 320))
        assertEquals(emptyList<String>(), problems(3840, 3840))
        // Exactly 2.3x is allowed.
        assertEquals(emptyList<String>(), problems(1000, 2300))
        assertEquals(emptyList<String>(), problems(2300, 1000))
    }

    @Test
    fun screenshotShortSideBelow320Fails() {
        assertEquals(listOf("short side is less than 320 px"), problems(319, 600))
        assertEquals(listOf("short side is less than 320 px"), problems(600, 319))
    }

    @Test
    fun screenshotLongSideAbove3840Fails() {
        assertEquals(listOf("long side is more than 3840 px"), problems(3000, 3841))
        assertEquals(listOf("long side is more than 3840 px"), problems(3841, 3000))
    }

    @Test
    fun screenshotLongerThan2Point3TimesTheShortSideFails() {
        assertEquals(listOf("long side is more than 2.3x the short side"), problems(1000, 2301))
        assertEquals(listOf("long side is more than 2.3x the short side"), problems(2301, 1000))
    }

    @Test
    fun screenshotWithAlphaFails() {
        assertEquals(
            listOf("has an alpha channel; screenshots must be JPEG or 24-bit PNG (no alpha)"),
            problems(1080, 1920, hasAlpha = true),
        )
    }

    @Test
    fun screenshotOver8MegabytesFails() {
        assertEquals(emptyList<String>(), problems(1080, 1920, fileSizeBytes = 8L * 1024 * 1024))
        assertEquals(
            listOf("file is 8388609 bytes; screenshots can be at most 8 MB"),
            problems(1080, 1920, fileSizeBytes = 8L * 1024 * 1024 + 1),
        )
    }

    // Feature graphic

    @Test
    fun featureGraphicWithoutAlphaPasses() {
        assertEquals(emptyList<String>(), problems(1024, 500))
    }

    @Test
    fun featureGraphicWithAlphaFails() {
        assertEquals(
            listOf("has an alpha channel; a feature graphic must be a JPEG or 24-bit PNG (no alpha)"),
            problems(1024, 500, hasAlpha = true),
        )
    }

    // Icon

    @Test
    fun iconWithAlphaPasses() {
        assertEquals(emptyList<String>(), problems(512, 512, hasAlpha = true))
        assertEquals(emptyList<String>(), problems(512, 512, hasAlpha = true, fileSizeBytes = 1024L * 1024))
    }

    @Test
    fun iconWithoutAlphaFails() {
        assertEquals(
            listOf("has no alpha channel; the app icon must be a 32-bit PNG (with alpha)"),
            problems(512, 512, hasAlpha = false),
        )
    }

    @Test
    fun iconOver1024KilobytesFails() {
        assertEquals(
            listOf("file is 1048577 bytes; the app icon can be at most 1024 KB"),
            problems(512, 512, hasAlpha = true, fileSizeBytes = 1024L * 1024 + 1),
        )
    }

    // Report line

    @Test
    fun violationNamesTheAssetAndListsEveryProblem() {
        assertEquals(
            "dashboard_phone (400x2000): long side is more than 2.3x the short side",
            PlayStoreAssetChecks.violation(asset(400, 2000, name = "dashboard_phone")),
        )
        assertEquals(
            "tiny (100x4000): short side is less than 320 px; long side is more than 3840 px; " +
                "long side is more than 2.3x the short side; " +
                "has an alpha channel; screenshots must be JPEG or 24-bit PNG (no alpha)",
            PlayStoreAssetChecks.violation(asset(100, 4000, hasAlpha = true, name = "tiny")),
        )
        assertNull(PlayStoreAssetChecks.violation(asset(1080, 1920)))
    }

    // Preparing the PNG

    @Test
    fun screenshotIsFlattenedOntoWhiteAndWrittenWithoutAlpha() {
        val file = writePng(translucent(1080, 1920))

        val rendered = preparePlayStorePng("shot", file)

        assertEquals(RenderedAsset("shot", 1080, 1920, hasAlpha = false, fileSizeBytes = file.length()), rendered)
        val written = ImageIO.read(file)
        assertFalse(written.colorModel.hasAlpha())
        assertEquals(24, written.colorModel.pixelSize)
        // Transparent pixels become white, opaque ones keep their color.
        assertEquals(Color.WHITE.rgb, written.getRGB(0, 0))
        assertEquals(Color.RED.rgb, written.getRGB(1, 0))
        assertTrue(PlayStoreAssetChecks.problems(rendered).isEmpty())
    }

    @Test
    fun featureGraphicIsWrittenWithoutAlpha() {
        val file = writePng(translucent(1024, 500))

        val rendered = preparePlayStorePng("feature", file)

        assertFalse(rendered.hasAlpha)
        assertTrue(PlayStoreAssetChecks.problems(rendered).isEmpty())
    }

    @Test
    fun iconKeepsItsAlpha() {
        val file = writePng(translucent(512, 512))

        val rendered = preparePlayStorePng("icon", file)

        assertTrue(rendered.hasAlpha)
        val written = ImageIO.read(file)
        assertEquals(32, written.colorModel.pixelSize)
        assertEquals(0, written.getRGB(0, 0) ushr 24)
        assertEquals(Color.RED.rgb, written.getRGB(1, 0))
        assertTrue(PlayStoreAssetChecks.problems(rendered).isEmpty())
    }

    /** An ARGB image that is fully transparent except for an opaque red pixel at (1, 0). */
    private fun translucent(width: Int, height: Int) =
        BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB).apply { setRGB(1, 0, Color.RED.rgb) }

    private fun writePng(image: BufferedImage): File {
        val file = Files.createTempFile("play-store-asset", ".png").toFile().apply { deleteOnExit() }
        ImageIO.write(image, "png", file)
        return file
    }
}
