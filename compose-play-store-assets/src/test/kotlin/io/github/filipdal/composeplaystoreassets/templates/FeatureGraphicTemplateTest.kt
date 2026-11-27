package io.github.filipdal.composeplaystoreassets.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziComposeOptions
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.size
import io.github.filipdal.composeplaystoreassets.ui.model.DisplayConfig
import io.github.filipdal.composeplaystoreassets.ui.model.FrameConfig
import org.junit.Assert.assertEquals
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
 * Renders [FeatureGraphicTemplate] on a 1024x500 px feature graphic canvas (1 dp = 1 px) and
 * checks its layout through distinct colors: a blue background, a white headline, a yellow
 * subtitle, a red frame without shadow, green screen content, a magenta status bar and a cyan
 * navigation bar.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FeatureGraphicTemplateTest {

    private val width = 1024
    private val height = 500

    // 8 % of the 500 px canvas height.
    private val padding = 40

    // The device side is the right 40 % of the canvas width, inside the padding.
    private val deviceAreaLeft = width - padding - (width * 0.4f).toInt()

    private val background = SolidColor(Color.Blue)
    private val headlineStyle = ShowcaseTemplateDefaults.HeadlineStyle.copy(color = Color.White)
    private val subtitleStyle = ShowcaseTemplateDefaults.SubtitleStyle.copy(color = Color.Yellow)
    private val frame = FrameConfig(
        frameColor = Color.Red,
        frameThickness = 12.dp,
        frameCornerRadius = 36.dp,
        shadowSize = 0.dp,
        shadowColor = Color.Transparent,
    )
    private val statusBar: @Composable () -> Unit = { Box(Modifier.background(Color.Magenta)) }
    private val navigationBar: @Composable () -> Unit = { Box(Modifier.background(Color.Cyan)) }
    private val screen: @Composable () -> Unit = {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Green)
        )
    }

    @Test
    fun `headline is on the left, device on the right, and nothing is clipped`() {
        for ((name, displayConfig) in listOf("phone" to DisplayConfig.Phone, "tablet10" to DisplayConfig.Tablet10)) {
            val image = capture("feature_graphic_template_$name.png") {
                FeatureGraphicTemplate(
                    headline = "Keep your finances under control",
                    subtitle = "Every account in one place",
                    background = background,
                    headlineStyle = headlineStyle,
                    subtitleStyle = subtitleStyle,
                    displayConfig = displayConfig,
                    frameConfig = frame,
                    statusBar = statusBar,
                    navigationBar = navigationBar,
                ) {
                    screen()
                }
            }

            val headline = checkNotNull(bounds(image, Color.White)) { "No headline drawn ($name)" }
            val subtitle = checkNotNull(bounds(image, Color.Yellow)) { "No subtitle drawn ($name)" }
            val device = checkNotNull(bounds(image, Color.Red)) { "No device drawn ($name)" }
            assertEdgesAreBackground(image, bottom = true)
            assertInside(headline, "Headline ($name)")
            assertInside(subtitle, "Subtitle ($name)")
            assertInside(device, "Device ($name)")
            // Texts on the left, stacked; device on the right, in the device side of the canvas.
            assertTrue("Headline not left of the device ($name): $headline, $device", headline.right < device.left)
            assertTrue("Subtitle not left of the device ($name): $subtitle, $device", subtitle.right < device.left)
            assertTrue("Subtitle not below the headline ($name): $headline, $subtitle", headline.bottom < subtitle.top)
            assertTrue("Headline reaches the device side ($name): $headline", headline.right < deviceAreaLeft - padding)
            assertTrue("Device not on the device side ($name): $device", device.left >= deviceAreaLeft)
            assertEquals(
                "Device not centered on its side ($name)",
                (deviceAreaLeft + width - padding) / 2.0,
                (device.left + device.right + 1) / 2.0,
                1.0,
            )
            // The texts are centered vertically on the canvas.
            assertEquals(
                "Texts not centered vertically ($name)",
                height / 2.0,
                (headline.top + subtitle.bottom + 1) / 2.0,
                height * 0.05,
            )
            // The device keeps the aspect ratio of the framed screen and fills the height inside the padding.
            val deviceWidth = displayConfig.screenWidth.value + 24f
            val deviceHeight = displayConfig.screenHeight.value + 24f
            assertEquals(deviceWidth / deviceHeight, device.width.toFloat() / device.height, 0.01f)
            assertNear("Device does not fill the height ($name): $device", height - 2 * padding, device.height, 2)
            assertBarsInside(image, device, navigationBarVisible = true)
            assertTrue("No screen content ($name)", bounds(image, Color.Green) != null)
        }
    }

    @Test
    fun `tilted device is smaller so that it stays inside the padding`() {
        val upright = capture("feature_graphic_template_upright.png") {
            FeatureGraphicTemplate(headline = "Tilted", background = background, frameConfig = frame) { screen() }
        }
        for (rotation in listOf(15f, -15f)) {
            val image = capture("feature_graphic_template_tilted_${rotation.toInt()}.png") {
                FeatureGraphicTemplate(
                    headline = "Tilted",
                    background = background,
                    headlineStyle = headlineStyle,
                    deviceRotation = rotation,
                    frameConfig = frame,
                ) {
                    screen()
                }
            }

            val headline = checkNotNull(bounds(image, Color.White)) { "No headline drawn ($rotation)" }
            val device = checkNotNull(bounds(image, Color.Red)) { "No device drawn ($rotation)" }
            val uprightDevice = checkNotNull(bounds(upright, Color.Red))
            assertEdgesAreBackground(image, bottom = true)
            assertTrue("Headline not left of the device ($rotation)", headline.right < device.left)
            // The rotated bounding box stays inside the padding and fills its height, less the few
            // pixels that the rounded corners of the frame give away when tilted.
            assertTrue(
                "Tilted device outside the padding ($rotation): $device",
                device.left >= deviceAreaLeft - 1 && device.top >= padding - 1 &&
                    device.right <= width - padding && device.bottom <= height - padding,
            )
            assertNear("Tilted device does not fill the height ($rotation): $device", height - 2 * padding, device.height, 10)
            // The bounding box of a tilted device is wider than the upright device.
            assertTrue("Device not tilted ($rotation): $uprightDevice, $device", device.width > uprightDevice.width + 20)
            assertTrue("No screen content ($rotation)", bounds(image, Color.Green) != null)
        }
    }

    @Test
    fun `cropped device bleeds off the bottom edge only`() {
        val image = capture("feature_graphic_template_cropped.png") {
            FeatureGraphicTemplate(
                headline = "Never miss a payment",
                background = background,
                headlineStyle = headlineStyle,
                deviceCropped = true,
                frameConfig = frame,
                statusBar = statusBar,
                navigationBar = navigationBar,
            ) {
                screen()
            }
        }

        val headline = checkNotNull(bounds(image, Color.White)) { "No headline drawn" }
        val device = checkNotNull(bounds(image, Color.Red)) { "No device drawn" }
        assertEdgesAreBackground(image, bottom = false)
        assertInside(headline, "Headline")
        assertTrue("Headline not left of the device: $headline, $device", headline.right < device.left)
        // The device starts at the top padding, reaches the bottom edge and stays inside the sides.
        assertNear("Device does not start at the padding", padding, device.top, 1)
        assertEquals("Device does not bleed off the bottom", height - 1, device.bottom)
        assertTrue("Device outside its side: $device", device.left >= deviceAreaLeft && device.right < width - padding)
        // About 60 % of the device height is visible.
        val fullHeight = device.width * (800f + 24f) / (360f + 24f)
        assertEquals(0.6f, device.height / fullHeight, 0.02f)
        // The status bar is drawn at the top of the screen; the navigation bar is cut off.
        assertBarsInside(image, device, navigationBarVisible = false)
    }

    @Test
    fun `headline slot is centered on the left side`() {
        val image = capture("feature_graphic_template_slot.png") {
            FeatureGraphicTemplate(
                headline = {
                    Box(
                        Modifier
                            .size(300.dp, 100.dp)
                            .background(Color.White)
                    )
                },
                background = background,
                frameConfig = frame,
                statusBar = statusBar,
                navigationBar = navigationBar,
            ) {
                screen()
            }
        }

        val headline = checkNotNull(bounds(image, Color.White)) { "No headline drawn" }
        val device = checkNotNull(bounds(image, Color.Red)) { "No device drawn" }
        assertEquals(300, headline.width)
        assertEquals(100, headline.height)
        // Centered between the left padding and the gap before the device side.
        assertEquals((padding + deviceAreaLeft - padding) / 2.0, (headline.left + headline.right + 1) / 2.0, 1.0)
        assertEquals(height / 2.0, (headline.top + headline.bottom + 1) / 2.0, 1.0)
        assertTrue("Headline not left of the device: $headline, $device", headline.right < device.left)
        assertEdgesAreBackground(image, bottom = true)
        assertInside(device, "Device")
        assertBarsInside(image, device, navigationBarVisible = true)
    }

    private fun assertNear(message: String, expected: Int, actual: Int, tolerance: Int) {
        assertTrue("$message (expected $expected +- $tolerance, was $actual)", abs(expected - actual) <= tolerance)
    }

    private fun assertBarsInside(image: BufferedImage, device: Bounds, navigationBarVisible: Boolean) {
        val status = checkNotNull(bounds(image, Color.Magenta)) { "No status bar drawn" }
        assertTrue("Status bar outside the device: $status, $device", status.within(device))
        assertTrue("Status bar not at the top of the device", status.top - device.top < device.height / 10)
        val navigation = bounds(image, Color.Cyan)
        if (navigationBarVisible) {
            checkNotNull(navigation) { "No navigation bar drawn" }
            assertTrue("Navigation bar outside the device: $navigation, $device", navigation.within(device))
            assertTrue("Navigation bar not at the bottom of the device", device.bottom - navigation.bottom < device.height / 10)
        } else {
            assertEquals(null, navigation)
        }
    }

    /** Every pixel in the outermost rows and columns (except the bottom row if not [bottom]) is background. */
    private fun assertEdgesAreBackground(image: BufferedImage, bottom: Boolean) {
        val blue = Color.Blue.toArgb()
        for (x in 0 until width) {
            assertEquals("Top edge at x = $x", blue, image.getRGB(x, 0))
            if (bottom) assertEquals("Bottom edge at x = $x", blue, image.getRGB(x, height - 1))
        }
        for (y in 0 until height) {
            assertEquals("Left edge at y = $y", blue, image.getRGB(0, y))
            assertEquals("Right edge at y = $y", blue, image.getRGB(width - 1, y))
        }
    }

    private fun assertInside(bounds: Bounds, what: String) {
        assertTrue(
            "$what touches the canvas edge: $bounds",
            bounds.left > 0 && bounds.top > 0 && bounds.right < width - 1 && bounds.bottom < height - 1,
        )
    }

    private fun capture(fileName: String, content: @Composable () -> Unit): BufferedImage {
        val file = File("build/outputs/roborazzi/$fileName")
        file.delete()
        captureRoboImage(
            filePath = file.path,
            roborazziOptions = RoborazziOptions(captureType = RoborazziOptions.CaptureType.Screenshot()),
            roborazziComposeOptions = RoborazziComposeOptions.Builder().size(width, height).build(),
        ) {
            content()
        }
        assertTrue("Roborazzi did not write ${file.absolutePath}", file.exists())
        val image = ImageIO.read(file)
        assertEquals(width, image.width)
        assertEquals(height, image.height)
        return image
    }

    /** Inclusive bounding box of every pixel of exactly [color], or `null` if there is none. */
    private fun bounds(image: BufferedImage, color: Color): Bounds? {
        val argb = color.toArgb()
        var left = Int.MAX_VALUE
        var top = Int.MAX_VALUE
        var right = -1
        var bottom = -1
        val row = IntArray(image.width)
        for (y in 0 until image.height) {
            image.getRGB(0, y, image.width, 1, row, 0, image.width)
            for (x in row.indices) {
                if (row[x] == argb) {
                    if (x < left) left = x
                    if (x > right) right = x
                    if (y < top) top = y
                    bottom = y
                }
            }
        }
        return if (right < 0) null else Bounds(left, top, right, bottom)
    }

    private data class Bounds(val left: Int, val top: Int, val right: Int, val bottom: Int) {
        val width: Int get() = right - left + 1
        val height: Int get() = bottom - top + 1

        fun within(other: Bounds): Boolean =
            left >= other.left && top >= other.top && right <= other.right && bottom <= other.bottom
    }
}
