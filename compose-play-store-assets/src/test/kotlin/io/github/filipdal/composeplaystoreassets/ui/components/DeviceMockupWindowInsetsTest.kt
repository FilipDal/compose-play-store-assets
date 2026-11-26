package io.github.filipdal.composeplaystoreassets.ui.components

import android.view.View
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.mandatorySystemGestures
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeContent
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeGestures
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.waterfall
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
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
import java.io.File

/**
 * Reads `WindowInsets` inside [DeviceMockup] and checks them in device dp.
 *
 * The host is 400x840 px at mdpi. The framed phone (360x800 dp + 20 dp frame) and the frameless
 * 400x840 dp display both fill it at exactly one pixel per device dp, so inset values are exact.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DeviceMockupWindowInsetsTest {

    private val frame = FrameConfig(
        frameColor = Color.Black,
        frameThickness = 20.dp,
        frameCornerRadius = 40.dp,
        shadowSize = 0.dp,
        shadowColor = Color.Transparent,
    )

    /** Fills the 400x840 px host without a frame at one pixel per dp. */
    private val hostSizedDisplay = DisplayConfig(
        screenWidth = 400.dp,
        screenHeight = 840.dp,
        densityDpi = 440,
    )

    @Test
    fun `presets use 24 dp status and navigation bars`() {
        for (preset in listOf(DisplayConfig.Phone, DisplayConfig.Tablet7, DisplayConfig.Tablet10)) {
            assertEquals(24.dp, preset.statusBarHeight)
            assertEquals(24.dp, preset.navigationBarHeight)
        }
    }

    @Test
    fun `framed mockup reports the default bar heights`() {
        val insets = readInsets("insets_default.png", DisplayConfig.Phone, frame)

        assertBars(insets, statusBar = 24.dp, navigationBar = 24.dp)
    }

    @Test
    fun `frameless mockup reports the default bar heights`() {
        val insets = readInsets("insets_default_frameless.png", hostSizedDisplay, frameConfig = null)

        assertBars(insets, statusBar = 24.dp, navigationBar = 24.dp)
    }

    @Test
    fun `custom bar heights are reported in device dp`() {
        val displayConfig = DisplayConfig.Phone.copy(statusBarHeight = 32.dp, navigationBarHeight = 48.dp)

        assertBars(readInsets("insets_custom.png", displayConfig, frame), statusBar = 32.dp, navigationBar = 48.dp)
        assertBars(
            readInsets(
                "insets_custom_frameless.png",
                hostSizedDisplay.copy(statusBarHeight = 32.dp, navigationBarHeight = 48.dp),
                frameConfig = null,
            ),
            statusBar = 32.dp,
            navigationBar = 48.dp,
        )
    }

    @Test
    fun `custom bar heights scale with the mockup density`() {
        // Half the host width: the mockup density is 0.5, so 40 dp are 20 px and still 40 dp.
        var insets: Map<String, DpInsets> = emptyMap()
        captureHost("insets_half_size.png") {
            Row {
                DeviceMockup(
                    modifier = Modifier.weight(1f),
                    displayConfig = hostSizedDisplay.copy(statusBarHeight = 40.dp, navigationBarHeight = 16.dp),
                ) {
                    insets = allInsets()
                }
                DeviceMockup(modifier = Modifier.weight(1f), displayConfig = hostSizedDisplay) {}
            }
        }

        assertBars(insets, statusBar = 40.dp, navigationBar = 16.dp)
    }

    @Test
    fun `zero bar heights report no insets of any type even when the host window has insets`() {
        val noBars = DisplayConfig.Phone.copy(statusBarHeight = 0.dp, navigationBarHeight = 0.dp)
        val hostInsets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 50, 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(10, 0, 10, 60))
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, 300))
            .build()

        for (frameConfig in listOf(frame, null)) {
            var hostSystemBars: DpInsets? = null
            var insets: Map<String, DpInsets> = emptyMap()
            captureHost("insets_zero_${frameConfig != null}.png") {
                hostSystemBars = WindowInsets.systemBars.toDpInsets()
                // Give the host window insets of its own: the activity content view replaces
                // whatever the window dispatches with hostInsets, for the whole host hierarchy.
                val hostView = LocalView.current
                DisposableEffect(Unit) {
                    val contentView = hostView.rootView.findViewById<View>(android.R.id.content)
                    ViewCompat.setOnApplyWindowInsetsListener(contentView) { _, _ -> hostInsets }
                    contentView.requestApplyInsets()
                    onDispose { ViewCompat.setOnApplyWindowInsetsListener(contentView, null) }
                }
                DeviceMockup(
                    modifier = Modifier.fillMaxWidth(),
                    displayConfig = noBars,
                    frameConfig = frameConfig,
                ) {
                    insets = allInsets()
                }
            }

            // The host did receive its insets, so a leak would show up below.
            assertTrue("Host did not receive its insets", checkNotNull(hostSystemBars).top > 0.dp)
            assertEquals(allInsetNames, insets.keys)
            for ((name, value) in insets) {
                assertEquals("$name (frame: ${frameConfig != null})", DpInsets.Zero, value)
            }
        }
    }

    @Test
    fun `two mockups in one composition see their own insets`() {
        var first: Map<String, DpInsets> = emptyMap()
        var second: Map<String, DpInsets> = emptyMap()
        captureHost("insets_two_mockups.png") {
            Row {
                DeviceMockup(
                    modifier = Modifier.weight(1f),
                    displayConfig = hostSizedDisplay.copy(statusBarHeight = 20.dp, navigationBarHeight = 0.dp),
                ) {
                    first = allInsets()
                }
                DeviceMockup(
                    modifier = Modifier.weight(1f),
                    displayConfig = hostSizedDisplay.copy(statusBarHeight = 36.dp, navigationBarHeight = 48.dp),
                ) {
                    second = allInsets()
                }
            }
        }

        assertBars(first, statusBar = 20.dp, navigationBar = 0.dp)
        assertBars(second, statusBar = 36.dp, navigationBar = 48.dp)
    }

    private fun readInsets(
        fileName: String,
        displayConfig: DisplayConfig,
        frameConfig: FrameConfig?,
    ): Map<String, DpInsets> {
        var insets: Map<String, DpInsets> = emptyMap()
        captureHost(fileName) {
            DeviceMockup(
                modifier = Modifier.fillMaxWidth(),
                displayConfig = displayConfig,
                frameConfig = frameConfig,
            ) {
                insets = allInsets()
            }
        }
        return insets
    }

    private fun captureHost(fileName: String, content: @Composable () -> Unit) {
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
    }

    private fun assertBars(insets: Map<String, DpInsets>, statusBar: Dp, navigationBar: Dp) {
        assertEquals(allInsetNames, insets.keys)
        val bars = DpInsets(left = 0.dp, top = statusBar, right = 0.dp, bottom = navigationBar)
        assertEquals(DpInsets(0.dp, statusBar, 0.dp, 0.dp), insets["statusBars"])
        assertEquals(DpInsets(0.dp, 0.dp, 0.dp, navigationBar), insets["navigationBars"])
        assertEquals(bars, insets["systemBars"])
        assertEquals(bars, insets["safeDrawing"])
        assertEquals(bars, insets["safeContent"])
        assertEquals(DpInsets.Zero, insets["ime"])
    }

    private data class DpInsets(val left: Dp, val top: Dp, val right: Dp, val bottom: Dp) {
        companion object {
            val Zero = DpInsets(0.dp, 0.dp, 0.dp, 0.dp)
        }
    }

    private val allInsetNames = setOf(
        "statusBars", "navigationBars", "systemBars", "safeDrawing", "safeContent", "safeGestures",
        "ime", "captionBar", "displayCutout", "systemGestures", "mandatorySystemGestures",
        "tappableElement", "waterfall",
    )

    @Composable
    private fun allInsets(): Map<String, DpInsets> = mapOf(
        "statusBars" to WindowInsets.statusBars.toDpInsets(),
        "navigationBars" to WindowInsets.navigationBars.toDpInsets(),
        "systemBars" to WindowInsets.systemBars.toDpInsets(),
        "safeDrawing" to WindowInsets.safeDrawing.toDpInsets(),
        "safeContent" to WindowInsets.safeContent.toDpInsets(),
        "safeGestures" to WindowInsets.safeGestures.toDpInsets(),
        "ime" to WindowInsets.ime.toDpInsets(),
        "captionBar" to WindowInsets.captionBar.toDpInsets(),
        "displayCutout" to WindowInsets.displayCutout.toDpInsets(),
        "systemGestures" to WindowInsets.systemGestures.toDpInsets(),
        "mandatorySystemGestures" to WindowInsets.mandatorySystemGestures.toDpInsets(),
        "tappableElement" to WindowInsets.tappableElement.toDpInsets(),
        "waterfall" to WindowInsets.waterfall.toDpInsets(),
    )

    /** This side's insets converted to dp with the density the caller sees. */
    @Composable
    private fun WindowInsets.toDpInsets(): DpInsets {
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        return with(density) {
            DpInsets(
                left = getLeft(density, layoutDirection).toDp(),
                top = getTop(density).toDp(),
                right = getRight(density, layoutDirection).toDp(),
                bottom = getBottom(density).toDp(),
            )
        }
    }
}
