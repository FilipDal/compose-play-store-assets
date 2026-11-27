package io.github.filipdal.composeplaystoreassets.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.util.TypedValue
import android.view.LayoutInflater
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziComposeOptions
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.size
import io.github.filipdal.composeplaystoreassets.test.R
import io.github.filipdal.composeplaystoreassets.ui.model.DisplayConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * Checks that Android resources read through `LocalContext` inside [DeviceMockup] follow
 * [DisplayConfig], using the test resources `test_mode_name` and `test_mode_color`, which have a
 * `values-night` variant ("night", magenta) next to the default one ("day", green).
 *
 * The host is 400x840 px at mdpi and the frameless 400x840 dp display fills it at one pixel per
 * device dp.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DeviceMockupResourcesTest {

    private val display = DisplayConfig(
        screenWidth = 400.dp,
        screenHeight = 840.dp,
        densityDpi = 440,
        fontScale = 1.3f,
    )

    private val day = Color(0xFF00FF00)
    private val night = Color(0xFFFF00FF)

    @Test
    fun `isDarkMode true resolves values-night resources`() {
        val resources = readResources("resources_dark.png", display.copy(isDarkMode = true))

        assertEquals("night", resources.name)
        assertEquals(night, resources.color)
        assertEquals("day", resources.hostName)
        assertEquals(night.toArgb(), resources.image.getRGB(200, 420))
    }

    @Test
    fun `isDarkMode false resolves default resources`() {
        val resources = readResources("resources_light.png", display.copy(isDarkMode = false))

        assertEquals("day", resources.name)
        assertEquals(day, resources.color)
        assertEquals(day.toArgb(), resources.image.getRGB(200, 420))
    }

    @Test
    fun `status and navigation bar slots resolve the same resources as the content`() {
        var statusBarName: String? = null
        var navigationBarName: String? = null
        captureHost("resources_bars.png") {
            DeviceMockup(
                modifier = Modifier.fillMaxWidth(),
                displayConfig = display.copy(isDarkMode = true),
                statusBar = { statusBarName = stringResource(R.string.test_mode_name) },
                navigationBar = { navigationBarName = stringResource(R.string.test_mode_name) },
            ) {}
        }

        assertEquals("night", statusBarName)
        assertEquals("night", navigationBarName)
    }

    @Test
    fun `context resources use the simulated configuration`() {
        var context: Context? = null
        captureHost("resources_configuration.png") {
            DeviceMockup(
                modifier = Modifier.fillMaxWidth(),
                displayConfig = display.copy(isDarkMode = true),
            ) {
                context = LocalContext.current
            }
        }

        val config = checkNotNull(context).resources.configuration
        assertEquals(Configuration.UI_MODE_NIGHT_YES, config.uiMode and Configuration.UI_MODE_NIGHT_MASK)
        assertEquals(440, config.densityDpi)
        assertEquals(400, config.screenWidthDp)
        assertEquals(840, config.screenHeightDp)
        assertEquals(1.3f, config.fontScale)
    }

    @Test
    fun `context is a wrapper that unwraps to the host activity and resolves theme attributes`() {
        var hostContext: Context? = null
        var context: Context? = null
        captureHost("resources_context.png") {
            hostContext = LocalContext.current
            DeviceMockup(
                modifier = Modifier.fillMaxWidth(),
                displayConfig = display.copy(isDarkMode = true),
            ) {
                context = LocalContext.current
            }
        }

        val mockupContext = checkNotNull(context)
        assertTrue("Not a ContextWrapper: $mockupContext", mockupContext is ContextWrapper)
        assertNotNull("No host activity", mockupContext.findActivity())
        assertSame(checkNotNull(hostContext).findActivity(), mockupContext.findActivity())

        val value = TypedValue()
        assertTrue(
            "Theme attribute did not resolve",
            mockupContext.theme.resolveAttribute(android.R.attr.colorBackground, value, true),
        )
        // Views inflated from the content's context resolve resources against it as well.
        assertSame(mockupContext, LayoutInflater.from(mockupContext).context)
        assertEquals("night", mockupContext.getString(R.string.test_mode_name))
    }

    private class Resolved(
        val name: String,
        val color: Color,
        val hostName: String,
        val image: BufferedImage,
    )

    private fun readResources(fileName: String, displayConfig: DisplayConfig): Resolved {
        var name: String? = null
        var color: Color? = null
        var hostName: String? = null
        val image = captureHost(fileName) {
            hostName = stringResource(R.string.test_mode_name)
            DeviceMockup(
                modifier = Modifier.fillMaxWidth(),
                displayConfig = displayConfig,
            ) {
                name = stringResource(R.string.test_mode_name)
                color = colorResource(R.color.test_mode_color)
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(colorResource(R.color.test_mode_color))
                )
            }
        }
        return Resolved(checkNotNull(name), checkNotNull(color), checkNotNull(hostName), image)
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

    private fun Context.findActivity(): Activity? {
        var current: Context? = this
        while (current != null) {
            if (current is Activity) return current
            current = (current as? ContextWrapper)?.baseContext
        }
        return null
    }
}
