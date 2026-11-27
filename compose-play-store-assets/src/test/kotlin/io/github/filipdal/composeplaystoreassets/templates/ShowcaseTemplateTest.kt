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

/**
 * Renders the showcase templates on a 1080x1920 px canvas (1 dp = 1 px) and checks their layout
 * through distinct colors: a blue background, a white headline, a yellow subtitle, a red frame
 * without shadow, green screen content, a magenta status bar and a cyan navigation bar.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShowcaseTemplateTest {

    private val width = 1080
    private val height = 1920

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
    fun `headline is above the device and nothing is clipped`() {
        for ((name, displayConfig) in listOf("phone" to DisplayConfig.Phone, "tablet10" to DisplayConfig.Tablet10)) {
            val image = capture("showcase_template_$name.png") {
                ShowcaseTemplate(
                    headline = "Keep your finances under control",
                    background = background,
                    headlineStyle = headlineStyle,
                    displayConfig = displayConfig,
                    frameConfig = frame,
                    statusBar = statusBar,
                    navigationBar = navigationBar,
                ) {
                    screen()
                }
            }

            val headline = checkNotNull(bounds(image, Color.White)) { "No headline drawn ($name)" }
            val device = checkNotNull(bounds(image, Color.Red)) { "No device drawn ($name)" }
            assertEdgesAreBackground(image, bottom = true)
            assertTrue("Headline not above the device ($name): $headline, $device", headline.bottom < device.top)
            assertInside(device, "Device ($name)")
            assertInside(headline, "Headline ($name)")
            // The device is centered horizontally and keeps the aspect ratio of the framed screen.
            assertEquals("Device not centered ($name)", width / 2.0, (device.left + device.right + 1) / 2.0, 1.0)
            val deviceWidth = displayConfig.screenWidth.value + 24f
            val deviceHeight = displayConfig.screenHeight.value + 24f
            assertEquals(deviceWidth / deviceHeight, device.width.toFloat() / device.height, 0.01f)
            // The device fills the remaining space in at least one direction.
            assertTrue(
                "Device does not fill the remaining space ($name): $device",
                device.width >= width - 2 * 65 - 2 || device.bottom >= height - 65 - 2,
            )
            assertBarsInside(image, device, navigationBarVisible = true)
            assertTrue("No screen content ($name)", bounds(image, Color.Green) != null)
        }
    }

    @Test
    fun `subtitle is between the headline and the device`() {
        val image = capture("showcase_template_subtitle.png") {
            ShowcaseTemplate(
                headline = "Keep your finances under control",
                subtitle = "Every account and payment in one place",
                background = background,
                headlineStyle = headlineStyle,
                subtitleStyle = subtitleStyle,
                frameConfig = frame,
            ) {
                screen()
            }
        }

        val headline = checkNotNull(bounds(image, Color.White)) { "No headline drawn" }
        val subtitle = checkNotNull(bounds(image, Color.Yellow)) { "No subtitle drawn" }
        val device = checkNotNull(bounds(image, Color.Red)) { "No device drawn" }
        assertEdgesAreBackground(image, bottom = true)
        assertTrue("Subtitle not below the headline: $headline, $subtitle", headline.bottom < subtitle.top)
        assertTrue("Subtitle not above the device: $subtitle, $device", subtitle.bottom < device.top)
        assertInside(subtitle, "Subtitle")
        // The subtitle font is smaller than the headline font.
        assertTrue("Subtitle not smaller: $headline, $subtitle", subtitle.height < headline.height)
    }

    @Test
    fun `headline slot is centered at the top inside the padding`() {
        val image = capture("showcase_template_slot.png") {
            ShowcaseTemplate(
                headline = {
                    Box(
                        Modifier
                            .size(400.dp, 150.dp)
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
        // The padding is 6 % of the 1080 px canvas width, 64.8 px.
        assertTrue("Headline top ${headline.top} is not at the padding", headline.top in 64..65)
        assertEquals(400, headline.width)
        assertEquals(150, headline.height)
        assertEquals(width / 2.0, (headline.left + headline.right + 1) / 2.0, 1.0)
        assertTrue("Headline not above the device: $headline, $device", headline.bottom < device.top)
        assertEdgesAreBackground(image, bottom = true)
        assertInside(device, "Device")
        assertBarsInside(image, device, navigationBarVisible = true)
    }

    @Test
    fun `cropped template bleeds the device off the bottom edge only`() {
        val image = capture("cropped_showcase_template.png") {
            CroppedShowcaseTemplate(
                headline = "Never miss a payment",
                subtitle = "Reminders before every bill is due",
                background = background,
                headlineStyle = headlineStyle,
                subtitleStyle = subtitleStyle,
                frameConfig = frame,
                statusBar = statusBar,
                navigationBar = navigationBar,
            ) {
                screen()
            }
        }

        val headline = checkNotNull(bounds(image, Color.White)) { "No headline drawn" }
        val subtitle = checkNotNull(bounds(image, Color.Yellow)) { "No subtitle drawn" }
        val device = checkNotNull(bounds(image, Color.Red)) { "No device drawn" }
        assertEdgesAreBackground(image, bottom = false)
        assertInside(headline, "Headline")
        assertTrue("Subtitle not below the headline", headline.bottom < subtitle.top)
        assertTrue("Device not below the subtitle: $subtitle, $device", subtitle.bottom < device.top)
        // The device reaches the bottom edge, stays inside the sides and is centered.
        assertEquals("Device does not bleed off the bottom", height - 1, device.bottom)
        assertTrue("Device clipped at the sides: $device", device.left > 0 && device.right < width - 1)
        assertEquals(width / 2.0, (device.left + device.right + 1) / 2.0, 1.0)
        // About 80 % of the device height is visible.
        val fullHeight = device.width * (800f + 24f) / (360f + 24f)
        assertEquals(0.8f, device.height / fullHeight, 0.02f)
        // The status bar is drawn at the top of the screen; the navigation bar is cut off.
        assertBarsInside(image, device, navigationBarVisible = false)
    }

    @Test
    fun `cropped headline slot is placed like in the full template`() {
        val slot: @Composable () -> Unit = {
            Box(
                Modifier
                    .size(400.dp, 150.dp)
                    .background(Color.White)
            )
        }
        val full = capture("showcase_template_slot_reference.png") {
            ShowcaseTemplate(headline = slot, background = background, frameConfig = frame) { screen() }
        }
        val cropped = capture("cropped_showcase_template_slot.png") {
            CroppedShowcaseTemplate(headline = slot, background = background, frameConfig = frame) { screen() }
        }

        val fullHeadline = checkNotNull(bounds(full, Color.White))
        val croppedHeadline = checkNotNull(bounds(cropped, Color.White))
        assertEquals(fullHeadline, croppedHeadline)
        val fullDevice = checkNotNull(bounds(full, Color.Red))
        val croppedDevice = checkNotNull(bounds(cropped, Color.Red))
        assertEquals("Devices start at different heights", fullDevice.top, croppedDevice.top)
        assertTrue("Cropped device not larger: $fullDevice, $croppedDevice", croppedDevice.width > fullDevice.width)
        assertEquals(height - 1, croppedDevice.bottom)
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
