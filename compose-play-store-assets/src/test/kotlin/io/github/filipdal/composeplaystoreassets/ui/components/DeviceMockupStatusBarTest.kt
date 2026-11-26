package io.github.filipdal.composeplaystoreassets.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziComposeOptions
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.size
import io.github.filipdal.composeplaystoreassets.ui.model.DisplayConfig
import io.github.filipdal.composeplaystoreassets.ui.model.FrameConfig
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * Renders the `statusBar` slot of [DeviceMockup] and [SystemStatusBar] and checks the PNGs.
 *
 * As in [DeviceMockupScreenshotTest], the framed phone (360x800 dp screen + 20 dp frame) is
 * captured at 400x840 px, so one pixel is one device dp and the screen area spans x = 20 until
 * 380 and y = 20 until 820.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DeviceMockupStatusBarTest {

    private val frame = FrameConfig(
        frameColor = Color.Red,
        frameThickness = 20.dp,
        frameCornerRadius = 40.dp,
        shadowSize = 0.dp,
        shadowColor = Color.Transparent,
    )

    private val screenTop = 20
    private val screenLeft = 20
    private val screenRight = 380

    @Test
    fun `status bar is drawn only when the slot is set`() {
        val without = capture("status_bar_none.png", DisplayConfig.Phone, statusBar = null)
        val with = capture("status_bar_default.png", DisplayConfig.Phone) { SystemStatusBar() }

        // Without the slot the status bar area only shows the white content.
        for (y in screenTop until screenTop + 24) {
            for (x in 40 until 360) {
                assertEquals("Pixel at ($x, $y) without a status bar", Color.White.toArgb(), without.getRGB(x, y))
            }
        }
        // With the slot, the clock is drawn on the start side and the icons on the end side.
        val changed = changedPixels(without, with)
        assertTrue("Nothing drawn on the start side", changed.any { (x, _) -> x < 200 })
        assertTrue("Nothing drawn on the end side", changed.any { (x, _) -> x >= 200 })
    }

    @Test
    fun `status bar pixels lie only inside the top status bar height of the screen`() {
        for (height in listOf(24, 40, 52)) {
            val displayConfig = DisplayConfig.Phone.copy(statusBarHeight = height.dp)
            val without = capture("status_bar_${height}_none.png", displayConfig, statusBar = null)
            val with = capture("status_bar_$height.png", displayConfig) {
                SystemStatusBar(signalLevel = 2, wifiLevel = 1, batteryLevel = 0.5f, isCharging = true)
            }

            val changed = changedPixels(without, with)
            assertTrue("Nothing drawn at $height dp", changed.isNotEmpty())
            for ((x, y) in changed) {
                assertTrue("Pixel ($x, $y) outside the $height dp bar", y in screenTop until screenTop + height)
                assertTrue("Pixel ($x, $y) outside the screen", x in screenLeft until screenRight)
            }
            // The icons scale with the bar: the drawn area grows with the height.
            val rows = changed.map { it.second }
            assertTrue("Glyphs too small at $height dp", rows.max() - rows.min() >= height / 3)
        }
    }

    @Test
    fun `slot spans the full screen width and exactly the status bar height inside the clip`() {
        val image = capture("status_bar_slot_bounds.png", DisplayConfig.Phone.copy(statusBarHeight = 40.dp)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Green)
            )
        }

        val green = Color.Green.toArgb()
        assertEquals(green, image.getRGB(200, screenTop))
        assertEquals(green, image.getRGB(200, screenTop + 39))
        assertEquals(Color.White.toArgb(), image.getRGB(200, screenTop + 40))
        assertEquals(green, image.getRGB(screenLeft, 50))
        assertEquals(green, image.getRGB(screenRight - 1, 50))
        // The top corners are outside the 20 dp inner radius of the frame, so the bar is clipped.
        assertNotEquals(green, image.getRGB(screenLeft + 1, screenTop + 1))
        assertNotEquals(green, image.getRGB(screenRight - 2, screenTop + 1))
    }

    @Test
    fun `slot height is in device dp when the mockup is scaled down`() {
        // Two frameless 400x840 dp mockups side by side in the 400 px host: 0.5 px per device dp,
        // so the 40 dp bar is 20 px tall.
        val display = DisplayConfig(screenWidth = 400.dp, screenHeight = 840.dp, densityDpi = 440, statusBarHeight = 40.dp)
        val image = captureHost("status_bar_half_size.png") {
            Row {
                for (index in 0..1) {
                    DeviceMockup(
                        modifier = Modifier.weight(1f),
                        displayConfig = display,
                        statusBar = { Box(Modifier.background(Color.Green)) },
                    ) {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(Color.White)
                        )
                    }
                }
            }
        }

        for (x in listOf(0, 100, 199, 200, 399)) {
            assertEquals("x = $x, y = 19", Color.Green.toArgb(), image.getRGB(x, 19))
            assertEquals("x = $x, y = 20", Color.White.toArgb(), image.getRGB(x, 20))
        }
    }

    @Test
    fun `default content color follows isDarkMode`() {
        val gray = Color(0xFF808080)
        val content: @Composable () -> Unit = {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(gray)
            )
        }
        val light = capture("status_bar_light.png", DisplayConfig.Phone, content = content) { SystemStatusBar() }
        val dark = capture(
            "status_bar_dark.png",
            DisplayConfig.Phone.copy(isDarkMode = true),
            content = content,
        ) { SystemStatusBar() }

        val lightBar = barLuminances(light)
        val darkBar = barLuminances(dark)
        assertTrue("No dark glyph pixels in light mode", lightBar.any { it < 0x40 })
        assertTrue("Light glyph pixels in light mode", lightBar.none { it > 0x90 })
        assertTrue("No light glyph pixels in dark mode", darkBar.any { it > 0xC0 })
        assertTrue("Dark glyph pixels in dark mode", darkBar.none { it < 0x70 })
    }

    @Test
    fun `explicit content and background colors are used`() {
        val image = capture("status_bar_colors.png", DisplayConfig.Phone) {
            SystemStatusBar(contentColor = Color.Blue, backgroundColor = Color.Green)
        }

        // The background fills the bar up to its last row, and the glyphs use the content color.
        assertEquals(Color.Green.toArgb(), image.getRGB(200, screenTop + 23))
        assertEquals(Color.White.toArgb(), image.getRGB(200, screenTop + 24))
        val bar = image.getRGB(screenLeft, screenTop, screenRight - screenLeft, 24, null, 0, screenRight - screenLeft)
        assertTrue("No glyph in the content color", bar.any { it == Color.Blue.toArgb() })
    }

    @Test
    fun `mockup without the slot is unchanged by an empty slot`() {
        val without = capture("status_bar_unchanged_none.png", DisplayConfig.Phone, statusBar = null)
        val empty = capture("status_bar_unchanged_empty.png", DisplayConfig.Phone) {}

        assertArrayEquals(pixels(without), pixels(empty))
    }

    private fun capture(
        fileName: String,
        displayConfig: DisplayConfig,
        content: @Composable () -> Unit = {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.White)
            )
        },
        statusBar: (@Composable () -> Unit)?,
    ): BufferedImage = captureHost(fileName) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Blue)
        ) {
            DeviceMockup(
                modifier = Modifier.fillMaxWidth(),
                displayConfig = displayConfig,
                frameConfig = frame,
                statusBar = statusBar,
            ) {
                content()
            }
        }
    }

    private fun captureHost(fileName: String, content: @Composable () -> Unit): BufferedImage {
        val file = File("build/outputs/roborazzi/$fileName")
        file.delete()
        captureRoboImage(
            filePath = file.path,
            roborazziOptions = RoborazziOptions(captureType = RoborazziOptions.CaptureType.Screenshot()),
            roborazziComposeOptions = RoborazziComposeOptions.Builder().size(400, 840).build(),
        ) {
            content()
        }
        assertTrue("Roborazzi did not write ${file.absolutePath}", file.exists())
        return ImageIO.read(file)
    }

    /** Coordinates of every pixel that differs between [a] and [b]. */
    private fun changedPixels(a: BufferedImage, b: BufferedImage): List<Pair<Int, Int>> {
        val result = mutableListOf<Pair<Int, Int>>()
        for (y in 0 until a.height) {
            for (x in 0 until a.width) {
                if (a.getRGB(x, y) != b.getRGB(x, y)) result += x to y
            }
        }
        return result
    }

    /** Green channel of every pixel in the default 24 dp bar, away from the clipped corners. */
    private fun barLuminances(image: BufferedImage): List<Int> {
        val width = screenRight - screenLeft - 40
        return image.getRGB(screenLeft + 20, screenTop, width, 24, null, 0, width).map { (it shr 8) and 0xFF }
    }

    private fun pixels(image: BufferedImage): IntArray =
        image.getRGB(0, 0, image.width, image.height, null, 0, image.width)
}
