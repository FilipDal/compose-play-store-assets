package io.github.filipdal.composeplaystoreassets.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziComposeOptions
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.size
import io.github.filipdal.composeplaystoreassets.ui.model.DisplayConfig
import io.github.filipdal.composeplaystoreassets.ui.model.FrameConfig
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
 * Renders [DeviceMockup] with Robolectric native graphics and checks the resulting PNGs.
 *
 * The host is captured at mdpi, and the mockup (360x800 dp screen + 20 dp frame = 400x840 dp)
 * is captured at 400x840 px, so one pixel of the image is one device dp.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DeviceMockupScreenshotTest {

    private val frame = FrameConfig(
        frameColor = Color.Red,
        frameThickness = 20.dp,
        frameCornerRadius = 40.dp,
        shadowSize = 0.dp,
        shadowColor = Color.Transparent,
    )

    private val hostBackground = Color.Blue

    @Test
    fun `dark mode mockup renders differently from light mode`() {
        val light = capture("device_mockup_light.png", DisplayConfig.Phone)
        val dark = capture("device_mockup_dark.png", DisplayConfig.Phone.copy(isDarkMode = true))

        assertEquals(Color.White.toArgb(), light.getRGB(200, 420))
        assertEquals(Color.Black.toArgb(), dark.getRGB(200, 420))
        assertNotEquals(pixels(light).toList(), pixels(dark).toList())
    }

    @Test
    fun `content fills exactly the screen area inside the frame`() {
        val image = capture("device_mockup_geometry.png", DisplayConfig.Phone)

        // Frame on all four sides.
        assertEquals(Color.Red.toArgb(), image.getRGB(10, 420))
        assertEquals(Color.Red.toArgb(), image.getRGB(389, 420))
        assertEquals(Color.Red.toArgb(), image.getRGB(200, 10))
        assertEquals(Color.Red.toArgb(), image.getRGB(200, 829))
        // Content starts right inside the frame on every side.
        assertEquals(Color.White.toArgb(), image.getRGB(21, 420))
        assertEquals(Color.White.toArgb(), image.getRGB(378, 420))
        assertEquals(Color.White.toArgb(), image.getRGB(200, 21))
        assertEquals(Color.White.toArgb(), image.getRGB(200, 818))
    }

    @Test
    fun `content is clipped to the inner rounded corners`() {
        // The border is drawn on top of the content, so use a translucent frame to see what is
        // underneath it.
        val translucentFrame = frame.copy(frameColor = Color.Red.copy(alpha = 0.5f))
        val image = capture("device_mockup_clip.png", DisplayConfig.Phone, translucentFrame)

        // Just inside the corner of the padded screen area, but outside the 20 dp inner radius:
        // the white content must not be drawn there, so only red over the blue host shows.
        for ((x, y) in listOf(21 to 21, 378 to 21, 21 to 818, 378 to 818)) {
            val green = (image.getRGB(x, y) shr 8) and 0xFF
            assertTrue("Content drawn outside the inner corner at ($x, $y), green=$green", green < 16)
        }
        // Away from the corners the white content is still drawn right up to the frame.
        assertEquals(Color.White.toArgb(), image.getRGB(200, 21))
    }

    @Test
    fun `content sees the simulated configuration and screen width`() {
        val displayConfig = DisplayConfig(
            screenWidth = 360.dp,
            screenHeight = 800.dp,
            densityDpi = 440,
            isDarkMode = true,
            fontScale = 1.3f,
        )
        var configuration: Configuration? = null
        var darkTheme: Boolean? = null
        var contentWidth: Dp? = null
        var contentHeight: Dp? = null

        capture("device_mockup_configuration.png", displayConfig) {
            configuration = LocalConfiguration.current
            darkTheme = isSystemInDarkTheme()
            BoxWithConstraints(Modifier.fillMaxSize()) {
                contentWidth = maxWidth
                contentHeight = maxHeight
            }
        }

        val config = checkNotNull(configuration)
        assertEquals(true, darkTheme)
        assertEquals(Configuration.UI_MODE_NIGHT_YES, config.uiMode and Configuration.UI_MODE_NIGHT_MASK)
        assertEquals(440, config.densityDpi)
        assertEquals(360, config.screenWidthDp)
        assertEquals(800, config.screenHeightDp)
        assertEquals(360, config.smallestScreenWidthDp)
        assertEquals(Configuration.ORIENTATION_PORTRAIT, config.orientation)
        assertEquals(1.3f, config.fontScale, 0f)
        assertDpEquals(360.dp, checkNotNull(contentWidth))
        assertDpEquals(800.dp, checkNotNull(contentHeight))
    }

    @Test
    fun `content padded by system bar insets starts below the status bar`() {
        val image = capture("device_mockup_insets.png", DisplayConfig.Phone) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.White)
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.systemBars)
                        .background(Color.Black)
                )
            }
        }

        // The screen area spans y = 20 until 820 (exclusive). The default status bar is 24 dp, so
        // the padded content starts at y = 44; the 24 dp navigation bar ends it at y = 796.
        assertEquals(Color.White.toArgb(), image.getRGB(200, 43))
        assertEquals(Color.Black.toArgb(), image.getRGB(200, 44))
        assertEquals(Color.Black.toArgb(), image.getRGB(200, 795))
        assertEquals(Color.White.toArgb(), image.getRGB(200, 796))
        // No side insets: the padded content reaches the frame on the left and right.
        assertEquals(Color.Black.toArgb(), image.getRGB(21, 420))
        assertEquals(Color.Black.toArgb(), image.getRGB(378, 420))
    }

    @Test
    fun `light mode clears night bits of the host configuration`() {
        val base = Configuration().apply {
            uiMode = Configuration.UI_MODE_TYPE_NORMAL or Configuration.UI_MODE_NIGHT_YES
        }

        val result = simulatedConfiguration(base, DisplayConfig.Phone)

        assertEquals(Configuration.UI_MODE_NIGHT_NO, result.uiMode and Configuration.UI_MODE_NIGHT_MASK)
        assertEquals(Configuration.UI_MODE_TYPE_NORMAL, result.uiMode and Configuration.UI_MODE_TYPE_MASK)
        // The host configuration is left untouched.
        assertEquals(Configuration.UI_MODE_NIGHT_YES, base.uiMode and Configuration.UI_MODE_NIGHT_MASK)
    }

    private fun capture(
        fileName: String,
        displayConfig: DisplayConfig,
        frameConfig: FrameConfig = frame,
        screenContent: @Composable () -> Unit = {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(if (isSystemInDarkTheme()) Color.Black else Color.White)
            )
        },
    ): BufferedImage {
        val file = File("build/outputs/roborazzi/$fileName")
        file.delete()
        captureRoboImage(
            filePath = file.path,
            roborazziOptions = RoborazziOptions(captureType = RoborazziOptions.CaptureType.Screenshot()),
            roborazziComposeOptions = RoborazziComposeOptions.Builder().size(400, 840).build(),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(hostBackground)
            ) {
                DeviceMockup(
                    modifier = Modifier.fillMaxWidth(),
                    displayConfig = displayConfig,
                    frameConfig = frameConfig,
                ) {
                    screenContent()
                }
            }
        }
        assertTrue("Roborazzi did not write ${file.absolutePath}", file.exists())
        return ImageIO.read(file)
    }

    private fun pixels(image: BufferedImage): IntArray =
        image.getRGB(0, 0, image.width, image.height, null, 0, image.width)

    private fun assertDpEquals(expected: Dp, actual: Dp) {
        assertEquals(expected.value, actual.value, 0.5f)
    }
}
