package io.github.filipdal.composeplaystoreassets.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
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
import kotlin.math.abs

/**
 * Renders the `navigationBar` slot of [DeviceMockup] and [SystemNavigationBar] and checks the PNGs.
 *
 * As in [DeviceMockupStatusBarTest], the framed phone (360x800 dp screen + 20 dp frame) is
 * captured at 400x840 px, so one pixel is one device dp and the screen area spans x = 20 until
 * 380 and y = 20 until 820. The screen's horizontal center is the pixel boundary at x = 200.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DeviceMockupNavigationBarTest {

    private val frame = FrameConfig(
        frameColor = Color.Red,
        frameThickness = 20.dp,
        frameCornerRadius = 40.dp,
        shadowSize = 0.dp,
        shadowColor = Color.Transparent,
    )

    private val screenTop = 20
    private val screenBottom = 820
    private val screenLeft = 20
    private val screenRight = 380

    /** Sum of the first and last column of anything centered on the screen: 2 * 200 - 1. */
    private val centeredColumnSum = screenLeft + screenRight - 1

    @Test
    fun `navigation bar is drawn only when the slot is set`() {
        val without = capture("navigation_bar_none.png", DisplayConfig.Phone, navigationBar = null)
        val with = capture("navigation_bar_default.png", DisplayConfig.Phone) { SystemNavigationBar() }

        // Without the slot the navigation bar area only shows the white content.
        for (y in screenBottom - 24 until screenBottom) {
            for (x in 40 until 360) {
                assertEquals("Pixel at ($x, $y) without a navigation bar", Color.White.toArgb(), without.getRGB(x, y))
            }
        }
        assertTrue("Nothing drawn with the slot", changedPixels(without, with).isNotEmpty())
    }

    @Test
    fun `navigation bar pixels lie only inside the bottom navigation bar height of the screen`() {
        for (style in SystemNavigationBarStyle.entries) {
            for (height in listOf(24, 32, 48)) {
                val displayConfig = DisplayConfig.Phone.copy(navigationBarHeight = height.dp)
                val without = capture("navigation_bar_${height}_none.png", displayConfig, navigationBar = null)
                val with = capture("navigation_bar_${style.name.lowercase()}_$height.png", displayConfig) {
                    SystemNavigationBar(style = style)
                }

                val changed = changedPixels(without, with)
                assertTrue("Nothing drawn for $style at $height dp", changed.isNotEmpty())
                for ((x, y) in changed) {
                    assertTrue(
                        "Pixel ($x, $y) of $style outside the $height dp bar",
                        y in screenBottom - height until screenBottom,
                    )
                    assertTrue("Pixel ($x, $y) of $style outside the screen", x in screenLeft until screenRight)
                }

                // The glyphs scale with the bar height.
                val columns = changed.map { it.first }
                val rows = changed.map { it.second }
                when (style) {
                    // The handle is 4.5 times as wide as the bar is tall.
                    SystemNavigationBarStyle.Gesture -> assertNear(
                        "Handle width at $height dp",
                        expected = height * 4.5f,
                        actual = columns.max() - columns.min() + 1,
                    )
                    // The buttons are 0.36 times as tall as the bar.
                    SystemNavigationBarStyle.ThreeButton -> assertNear(
                        "Button height at $height dp",
                        expected = height * 0.36f,
                        actual = rows.max() - rows.min() + 1,
                    )
                }
            }
        }
    }

    @Test
    fun `gesture handle is centered in the bar`() {
        val without = capture("navigation_bar_center_none.png", DisplayConfig.Phone, navigationBar = null)
        val with = capture("navigation_bar_center.png", DisplayConfig.Phone) {
            SystemNavigationBar(style = SystemNavigationBarStyle.Gesture)
        }

        val changed = changedPixels(without, with)
        val columns = changed.map { it.first }
        val rows = changed.map { it.second }
        assertTrue(
            "Handle spans x = ${columns.min()}..${columns.max()}, not centered on x = 200",
            abs(columns.min() + columns.max() - centeredColumnSum) <= 1,
        )
        // The bar spans y = 796 until 820, so its middle is the boundary at y = 808.
        assertTrue(
            "Handle spans y = ${rows.min()}..${rows.max()}, not centered in the bar",
            abs(rows.min() + rows.max() - (2 * (screenBottom - 12) - 1)) <= 1,
        )
    }

    @Test
    fun `three button style draws three separate evenly spaced glyphs`() {
        val displayConfig = DisplayConfig.Phone.copy(navigationBarHeight = 48.dp)
        val without = capture("navigation_bar_buttons_none.png", displayConfig, navigationBar = null)
        val with = capture("navigation_bar_buttons.png", displayConfig) {
            SystemNavigationBar(style = SystemNavigationBarStyle.ThreeButton)
        }

        // Group the columns that contain glyph pixels into runs of adjacent columns.
        val columns = changedPixels(without, with).map { it.first }.distinct().sorted()
        val glyphs = mutableListOf<IntRange>()
        for (x in columns) {
            val last = glyphs.lastOrNull()
            if (last != null && x == last.last + 1) glyphs[glyphs.lastIndex] = last.first..x else glyphs += x..x
        }
        assertEquals("Glyphs at columns $glyphs", 3, glyphs.size)
        for (i in 0 until glyphs.size - 1) {
            val gap = glyphs[i + 1].first - glyphs[i].last - 1
            assertTrue("Gap of only $gap px between glyphs $glyphs", gap >= 48)
        }

        // The home button is in the middle and the other two are equally far from it.
        val centerSums = glyphs.map { it.first + it.last }
        assertTrue("Home glyph ${glyphs[1]} not centered", abs(centerSums[1] - centeredColumnSum) <= 1)
        val backDistance = centerSums[1] - centerSums[0]
        val recentsDistance = centerSums[2] - centerSums[1]
        assertTrue(
            "Glyphs $glyphs not evenly spaced",
            abs(backDistance - recentsDistance) <= 2,
        )
    }

    @Test
    fun `slot spans the full screen width and exactly the navigation bar height inside the clip`() {
        val image = capture(
            "navigation_bar_slot_bounds.png",
            DisplayConfig.Phone.copy(navigationBarHeight = 48.dp),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Green)
            )
        }

        val green = Color.Green.toArgb()
        assertEquals(green, image.getRGB(200, screenBottom - 1))
        assertEquals(green, image.getRGB(200, screenBottom - 48))
        assertEquals(Color.White.toArgb(), image.getRGB(200, screenBottom - 49))
        assertEquals(green, image.getRGB(screenLeft, screenBottom - 30))
        assertEquals(green, image.getRGB(screenRight - 1, screenBottom - 30))
        // The bottom corners are outside the 20 dp inner radius of the frame, so the bar is clipped.
        assertNotEquals(green, image.getRGB(screenLeft + 1, screenBottom - 2))
        assertNotEquals(green, image.getRGB(screenRight - 2, screenBottom - 2))
    }

    @Test
    fun `slot height is in device dp when the mockup is scaled down`() {
        // Two frameless 400x840 dp mockups side by side in the 400 px host: 0.5 px per device dp,
        // so each mockup is 420 px tall and its 40 dp bar covers y = 400 until 420.
        val display = DisplayConfig(screenWidth = 400.dp, screenHeight = 840.dp, densityDpi = 440, navigationBarHeight = 40.dp)
        val image = captureHost("navigation_bar_half_size.png") {
            Row {
                for (index in 0..1) {
                    DeviceMockup(
                        modifier = Modifier.weight(1f),
                        displayConfig = display,
                        navigationBar = { Box(Modifier.background(Color.Green)) },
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
            assertEquals("x = $x, y = 399", Color.White.toArgb(), image.getRGB(x, 399))
            assertEquals("x = $x, y = 400", Color.Green.toArgb(), image.getRGB(x, 400))
            assertEquals("x = $x, y = 419", Color.Green.toArgb(), image.getRGB(x, 419))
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
        for (style in SystemNavigationBarStyle.entries) {
            val displayConfig = DisplayConfig.Phone.copy(navigationBarHeight = 48.dp)
            val light = capture("navigation_bar_${style.name.lowercase()}_light.png", displayConfig, content = content) {
                SystemNavigationBar(style = style)
            }
            val dark = capture(
                "navigation_bar_${style.name.lowercase()}_dark.png",
                displayConfig.copy(isDarkMode = true),
                content = content,
            ) { SystemNavigationBar(style = style) }

            val lightBar = barLuminances(light, height = 48)
            val darkBar = barLuminances(dark, height = 48)
            assertTrue("No dark glyph pixels in light mode ($style)", lightBar.any { it < 0x40 })
            assertTrue("Light glyph pixels in light mode ($style)", lightBar.none { it > 0x90 })
            assertTrue("No light glyph pixels in dark mode ($style)", darkBar.any { it > 0xC0 })
            assertTrue("Dark glyph pixels in dark mode ($style)", darkBar.none { it < 0x70 })
        }
    }

    @Test
    fun `explicit content and background colors are used`() {
        for (style in SystemNavigationBarStyle.entries) {
            val image = capture("navigation_bar_${style.name.lowercase()}_colors.png", DisplayConfig.Phone) {
                SystemNavigationBar(style = style, contentColor = Color.Blue, backgroundColor = Color.Green)
            }

            // The background fills the bar from its first row, and the glyphs use the content color.
            assertEquals(Color.Green.toArgb(), image.getRGB(screenLeft + 30, screenBottom - 24))
            assertEquals(Color.White.toArgb(), image.getRGB(screenLeft + 30, screenBottom - 25))
            val width = screenRight - screenLeft
            val bar = image.getRGB(screenLeft, screenBottom - 24, width, 24, null, 0, width)
            assertTrue("No glyph in the content color ($style)", bar.any { it == Color.Blue.toArgb() })
        }
    }

    @Test
    fun `status and navigation bars are drawn together, each in its own area`() {
        val statusOnly = capture(
            "navigation_bar_status_only.png",
            DisplayConfig.Phone,
            statusBar = { SystemStatusBar() },
            navigationBar = null,
        )
        val both = capture(
            "navigation_bar_both.png",
            DisplayConfig.Phone,
            statusBar = { SystemStatusBar() },
        ) { SystemNavigationBar() }

        val changed = changedPixels(statusOnly, both)
        assertTrue("Navigation bar not drawn next to the status bar", changed.isNotEmpty())
        assertTrue(
            "Adding the navigation bar changed pixels outside it",
            changed.all { (_, y) -> y in screenBottom - 24 until screenBottom },
        )
        // The status bar is still there.
        val plain = capture("navigation_bar_both_none.png", DisplayConfig.Phone, navigationBar = null)
        assertTrue(
            "Status bar missing",
            changedPixels(plain, both).any { (_, y) -> y in screenTop until screenTop + 24 },
        )
    }

    @Test
    fun `mockup without the slot is unchanged by an empty slot and keeps its insets`() {
        // Content that pads by the system bars, so a change in the insets would move the gray box.
        val insetContent: @Composable () -> Unit = {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.White)
            ) {
                Box(
                    Modifier
                        .windowInsetsPadding(WindowInsets.systemBars)
                        .fillMaxSize()
                        .background(Color.Gray)
                )
            }
        }
        val without = capture(
            "navigation_bar_unchanged_none.png",
            DisplayConfig.Phone,
            content = insetContent,
            navigationBar = null,
        )
        val empty = capture("navigation_bar_unchanged_empty.png", DisplayConfig.Phone, content = insetContent) {}
        val drawn = capture("navigation_bar_unchanged_drawn.png", DisplayConfig.Phone, content = insetContent) {
            SystemNavigationBar()
        }

        assertArrayEquals(pixels(without), pixels(empty))
        // The content still stops 24 dp above the bottom of the screen when a bar is drawn.
        for (image in listOf(without, drawn)) {
            assertEquals(Color.Gray.toArgb(), image.getRGB(200, screenBottom - 25))
            assertEquals(Color.White.toArgb(), image.getRGB(screenLeft + 30, screenBottom - 24))
        }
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
        statusBar: (@Composable () -> Unit)? = null,
        navigationBar: (@Composable () -> Unit)?,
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
                navigationBar = navigationBar,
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

    private fun assertNear(message: String, expected: Float, actual: Int) {
        assertTrue("$message: expected about $expected px, was $actual px", abs(actual - expected) <= 3f)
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

    /** Green channel of every pixel in the bottom [height] dp bar, away from the clipped corners. */
    private fun barLuminances(image: BufferedImage, height: Int): List<Int> {
        val width = screenRight - screenLeft - 40
        return image.getRGB(screenLeft + 20, screenBottom - height, width, height, null, 0, width)
            .map { (it shr 8) and 0xFF }
    }

    private fun pixels(image: BufferedImage): IntArray =
        image.getRGB(0, 0, image.width, image.height, null, 0, image.width)
}
